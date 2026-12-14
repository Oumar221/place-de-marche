package sn.isep.marche.ui;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import sn.isep.marche.modele.Boutique;
import sn.isep.marche.service.BoutiqueService;
import sn.isep.marche.service.CompteService;
import sn.isep.marche.util.Format;

public class EcranBoutique extends Ecran {

    private final BoutiqueService boutiqueService = new BoutiqueService();
    private final CompteService compteService = new CompteService();
    private final CardLayout cartes = new CardLayout();
    private final JPanel contenu = new JPanel(cartes);
    private final JLabel infos = new JLabel();

    public EcranBoutique(FenetrePrincipale fenetre) {
        super(fenetre, "Ma boutique");
        contenu.setOpaque(false);

        JTextField nom = new JTextField(26);
        JTextArea description = new JTextArea(4, 26);
        description.setLineWrap(true);
        JTextField coordonnees = new JTextField(26);
        Formulaire f = new Formulaire()
                .ajouter("nom", "Nom de la boutique", nom)
                .ajouter("description", "Description", new JScrollPane(description))
                .ajouter("coordonnees", "Reversement (Wave, OM, banque)", coordonnees);
        JButton envoyer = Theme.bouton("Envoyer la demande");
        JPanel demande = new JPanel(new BorderLayout());
        demande.setBorder(BorderFactory.createTitledBorder("Demande d'ouverture de boutique"));
        demande.add(f.panneau(), BorderLayout.NORTH);
        demande.add(barreBoutons(envoyer), BorderLayout.CENTER);

        JPanel fiche = new JPanel(new BorderLayout());
        fiche.setOpaque(false);
        infos.setVerticalAlignment(JLabel.TOP);
        JButton actualiser = Theme.boutonSecondaire("Actualiser mon compte");
        fiche.add(infos, BorderLayout.CENTER);
        fiche.add(barreBoutons(actualiser), BorderLayout.SOUTH);

        JPanel enveloppe = new JPanel(new BorderLayout());
        enveloppe.setOpaque(false);
        enveloppe.add(demande, BorderLayout.NORTH);
        contenu.add(enveloppe, "demande");
        contenu.add(fiche, "fiche");
        add(contenu, BorderLayout.CENTER);

        envoyer.addActionListener(e -> Tache.lancer(this, f,
                () -> boutiqueService.demanderOuverture(nom.getText(), description.getText(), coordonnees.getText()),
                b -> {
                    Messages.info(this, "Demande envoyée. Un administrateur va la valider.");
                    rafraichir();
                }));
        actualiser.addActionListener(e -> Tache.lancer(this, compteService::rafraichir, u -> fenetre.construireMenu()));
    }

    @Override
    public void rafraichir() {
        Tache.lancer(this, boutiqueService::maBoutique, this::afficher);
    }

    private void afficher(Boutique b) {
        if (b == null) {
            cartes.show(contenu, "demande");
            return;
        }
        String statut = switch (b.getStatut()) {
            case EN_ATTENTE -> "<span style='color:#E8A33D'>En attente de validation</span>";
            case VALIDEE -> "<span style='color:#2E7D32'>Validée</span>";
            case SUSPENDUE -> "<span style='color:#C62828'>Suspendue</span>";
        };
        infos.setText("<html><h2>" + b.getNom() + "</h2>"
                + "<p><b>Statut :</b> " + statut + "</p>"
                + "<p><b>Description :</b> " + (b.getDescription() == null ? "" : b.getDescription()) + "</p>"
                + "<p><b>Reversement :</b> " + b.getCoordonneesReversement() + "</p>"
                + "<p><b>Taux de commission propre :</b> " + (b.getTauxCommission() == null ? "aucun (taux catégorie ou plateforme)" : Format.taux(b.getTauxCommission())) + "</p>"
                + "<p><b>Créée le :</b> " + Format.date(b.getDateCreation()) + "</p>"
                + "<br><p>Une fois la boutique validée, cliquez sur « Actualiser mon compte » pour accéder à l'espace vendeur.</p></html>");
        cartes.show(contenu, "fiche");
    }
}
