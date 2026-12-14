package sn.isep.marche.ui;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.math.BigDecimal;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import sn.isep.marche.modele.CritereRecherche;
import sn.isep.marche.modele.DonneeInvalideException;
import sn.isep.marche.modele.Facette;
import sn.isep.marche.modele.PageRecherche;
import sn.isep.marche.modele.ResultatRecherche;
import sn.isep.marche.modele.TriRecherche;
import sn.isep.marche.modele.ValeurFacette;
import sn.isep.marche.service.RechercheService;

public class EcranRecherche extends Ecran {

    private final RechercheService rechercheService = new RechercheService();
    private final CritereRecherche critere = new CritereRecherche();
    private final Tableau<ResultatRecherche> tableau = new Tableau<>(
            new String[]{"Produit", "Marque", "Catégorie", "Vendeur", "État", "Prix", "Dispo", "Note"},
            ResultatRecherche::getProduitNom, r -> r.getMarque() == null ? "" : r.getMarque(), ResultatRecherche::getCategorieNom,
            ResultatRecherche::getBoutiqueNom, r -> r.getEtat().name().toLowerCase(), r -> new Montant(r.getPrix()),
            ResultatRecherche::getDisponible, r -> r.getNote() == 0 ? "-" : String.format("%.1f", r.getNote()));
    private final JTextField texte = new JTextField(22);
    private final JTextField prixMin = new JTextField(5);
    private final JTextField prixMax = new JTextField(5);
    private final JComboBox<TriRecherche> tri = new JComboBox<>(TriRecherche.values());
    private final JPanel panneauFacettes = new JPanel();
    private final JLabel infoPage = new JLabel();
    private final JLabel erreurPrix = new JLabel(" ");
    private final Set<String> tranchePrix = new HashSet<>();
    private PageRecherche derniere;

    public EcranRecherche(FenetrePrincipale fenetre) {
        super(fenetre, "Rechercher un produit");
        critere.setTaille(20);
        tableau.largeurs(220, 80, 100, 110, 60, 90, 50, 40);

        JButton chercher = Theme.bouton("Rechercher");
        JButton effacer = Theme.boutonSecondaire("Effacer les filtres");
        JPanel haut = new JPanel(new FlowLayout(FlowLayout.LEFT));
        haut.setOpaque(false);
        haut.add(texte);
        haut.add(chercher);
        haut.add(new JLabel("   Trier par :"));
        haut.add(tri);
        haut.add(effacer);

        panneauFacettes.setLayout(new BoxLayout(panneauFacettes, BoxLayout.Y_AXIS));
        panneauFacettes.setBackground(java.awt.Color.WHITE);
        JScrollPane defFacettes = new JScrollPane(panneauFacettes);
        defFacettes.setPreferredSize(new Dimension(250, 0));
        defFacettes.getVerticalScrollBar().setUnitIncrement(16);
        defFacettes.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        defFacettes.setBorder(BorderFactory.createTitledBorder("Filtres"));

        JButton precedent = Theme.boutonSecondaire("< Précédent");
        JButton suivant = Theme.boutonSecondaire("Suivant >");
        JButton fiche = Theme.bouton("Voir la fiche / acheter");
        JPanel bas = new JPanel(new BorderLayout());
        bas.setOpaque(false);
        bas.add(barreBoutons(fiche), BorderLayout.WEST);
        JPanel pagination = barreBoutons(precedent, suivant);
        pagination.add(infoPage);
        bas.add(pagination, BorderLayout.EAST);

        JPanel centre = new JPanel(new BorderLayout(10, 8));
        centre.setOpaque(false);
        centre.add(haut, BorderLayout.NORTH);
        centre.add(defFacettes, BorderLayout.WEST);
        centre.add(tableau.defilement(), BorderLayout.CENTER);
        centre.add(bas, BorderLayout.SOUTH);
        add(centre, BorderLayout.CENTER);

        chercher.addActionListener(e -> nouvelleRecherche());
        texte.addActionListener(e -> nouvelleRecherche());
        tri.addActionListener(e -> nouvelleRecherche());
        effacer.addActionListener(e -> {
            texte.setText("");
            prixMin.setText("");
            prixMax.setText("");
            critere.setCategorieId(null);
            critere.getBoutiques().clear();
            critere.getMarques().clear();
            critere.getAttributs().clear();
            critere.setDisponibleSeulement(false);
            critere.setNoteMin(null);
            tranchePrix.clear();
            nouvelleRecherche();
        });
        precedent.addActionListener(e -> {
            if (critere.getPage() > 0) {
                critere.setPage(critere.getPage() - 1);
                rafraichir();
            }
        });
        suivant.addActionListener(e -> {
            if (derniere != null && critere.getPage() + 1 < derniere.getNombrePages()) {
                critere.setPage(critere.getPage() + 1);
                rafraichir();
            }
        });
        fiche.addActionListener(e -> ouvrirFiche());
        tableau.table().addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) {
                    ouvrirFiche();
                }
            }
        });
    }

    private void nouvelleRecherche() {
        critere.setPage(0);
        rafraichir();
    }

    @Override
    public void rafraichir() {
        erreurPrix.setText(" ");
        critere.setTexte(texte.getText());
        critere.setTri((TriRecherche) tri.getSelectedItem());
        try {
            critere.setPrixMin(lirePrix(prixMin.getText()));
            critere.setPrixMax(lirePrix(prixMax.getText()));
        } catch (DonneeInvalideException e) {
            erreurPrix.setText(e.getMessage());
            return;
        }
        Tache.lancer(this, () -> rechercheService.rechercher(critere), this::afficher);
    }

    private void afficher(PageRecherche page) {
        derniere = page;
        tableau.remplir(page.getResultats());
        infoPage.setText("Page " + (page.getPage() + 1) + " / " + page.getNombrePages() + " — "
                + page.getTotal() + " résultat(s) en " + page.getDureeMs() + " ms");
        construireFacettes(page.getFacettes());
    }

    private void construireFacettes(List<Facette> facettes) {
        panneauFacettes.removeAll();
        JPanel prix = bloc("Prix (FCFA)");
        JPanel ligne = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 0));
        ligne.setOpaque(false);
        ligne.add(prixMin);
        ligne.add(new JLabel("à"));
        ligne.add(prixMax);
        JButton ok = Theme.boutonSecondaire("OK");
        ok.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(Theme.PRIMAIRE), BorderFactory.createEmptyBorder(3, 6, 3, 6)));
        ok.addActionListener(e -> {
            tranchePrix.clear();
            nouvelleRecherche();
        });
        ligne.add(ok);
        ligne.setAlignmentX(Component.LEFT_ALIGNMENT);
        prix.add(ligne);
        erreurPrix.setForeground(Theme.ERREUR);
        erreurPrix.setFont(Theme.PETITE);
        prix.add(erreurPrix);
        panneauFacettes.add(prix);

        for (Facette f : facettes) {
            if (f.getValeurs().isEmpty()) {
                continue;
            }
            JPanel bloc = bloc(f.getNom());
            for (ValeurFacette v : f.getValeurs()) {
                JCheckBox cb = new JCheckBox(v.getLibelle() + " (" + v.getNombre() + ")", estCoche(f.getCode(), v.getValeur()));
                cb.setOpaque(false);
                cb.setFont(Theme.POLICE);
                cb.setEnabled(v.getNombre() > 0 || cb.isSelected());
                cb.addActionListener(e -> {
                    basculer(f.getCode(), v.getValeur(), cb.isSelected());
                    nouvelleRecherche();
                });
                bloc.add(cb);
            }
            panneauFacettes.add(bloc);
        }
        panneauFacettes.add(Box.createVerticalGlue());
        panneauFacettes.revalidate();
        panneauFacettes.repaint();
    }

    private JPanel bloc(String titre) {
        JPanel p = new JPanel();
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.setOpaque(false);
        p.setAlignmentX(Component.LEFT_ALIGNMENT);
        p.setBorder(BorderFactory.createEmptyBorder(6, 6, 6, 6));
        JLabel l = new JLabel(titre);
        l.setFont(Theme.POLICE_GRAS);
        l.setForeground(Theme.PRIMAIRE);
        p.add(l);
        return p;
    }

    private boolean estCoche(String code, String valeur) {
        if (code.startsWith("attr:")) {
            Set<String> s = critere.getAttributs().get(code.substring(5));
            return s != null && s.contains(valeur);
        }
        return switch (code) {
            case "categorie" -> valeur.equals(String.valueOf(critere.getCategorieId()));
            case "boutique" -> critere.getBoutiques().contains(Long.valueOf(valeur));
            case "marque" -> critere.getMarques().contains(valeur);
            case "prix" -> tranchePrix.contains(valeur);
            case "disponible" -> critere.isDisponibleSeulement();
            case "note" -> valeur.equals(String.valueOf(critere.getNoteMin()));
            default -> false;
        };
    }

    private void basculer(String code, String valeur, boolean coche) {
        if (code.startsWith("attr:")) {
            String nom = code.substring(5);
            Set<String> s = critere.getAttributs().computeIfAbsent(nom, k -> new HashSet<>());
            if (coche) {
                s.add(valeur);
            } else {
                s.remove(valeur);
                if (s.isEmpty()) {
                    critere.getAttributs().remove(nom);
                }
            }
            return;
        }
        switch (code) {
            case "categorie" -> critere.setCategorieId(coche ? Long.valueOf(valeur) : null);
            case "boutique" -> {
                if (coche) {
                    critere.getBoutiques().add(Long.valueOf(valeur));
                } else {
                    critere.getBoutiques().remove(Long.valueOf(valeur));
                }
            }
            case "marque" -> {
                if (coche) {
                    critere.getMarques().add(valeur);
                } else {
                    critere.getMarques().remove(valeur);
                }
            }
            case "prix" -> {
                tranchePrix.clear();
                if (coche) {
                    tranchePrix.add(valeur);
                    String[] bornes = valeur.split("-", -1);
                    prixMin.setText(bornes[0]);
                    prixMax.setText(bornes[1].isEmpty() ? "" : String.valueOf(Long.parseLong(bornes[1]) - 1));
                } else {
                    prixMin.setText("");
                    prixMax.setText("");
                }
            }
            case "disponible" -> critere.setDisponibleSeulement(coche);
            case "note" -> critere.setNoteMin(coche ? Integer.valueOf(valeur) : null);
            default -> {
            }
        }
    }

    private BigDecimal lirePrix(String saisie) {
        if (saisie == null || saisie.isBlank()) {
            return null;
        }
        BigDecimal b = EcranOffres.nombre(saisie, "prix");
        if (b.signum() < 0) {
            throw new DonneeInvalideException("prix", "Le prix ne peut pas être négatif");
        }
        return b;
    }

    private void ouvrirFiche() {
        ResultatRecherche r = tableau.selection();
        if (r == null) {
            Messages.info(this, "Sélectionnez un produit");
            return;
        }
        new DialogueFicheProduit(fenetre, r.getProduitId()).setVisible(true);
        rafraichir();
    }
}
