package sn.isep.marche.ui;

import java.awt.BorderLayout;
import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTextField;
import sn.isep.marche.modele.Categorie;
import sn.isep.marche.modele.DonneeInvalideException;
import sn.isep.marche.modele.EtatOffre;
import sn.isep.marche.modele.Offre;
import sn.isep.marche.modele.Produit;
import sn.isep.marche.service.CatalogueService;

public class EcranOffres extends Ecran {

    private final CatalogueService catalogueService = new CatalogueService();
    private final Tableau<Offre> tableau = new Tableau<>(
            new String[]{"Produit", "État", "Prix", "Stock", "Réservé", "Disponible", "Active"},
            Offre::getProduitNom, o -> o.getEtat().name().toLowerCase(), o -> new Montant(o.getPrix()),
            Offre::getStockPhysique, Offre::getStockReserve, Offre::getStockDisponible, o -> o.isActive() ? "Oui" : "Non");

    public EcranOffres(FenetrePrincipale fenetre) {
        super(fenetre, "Mes offres");
        JButton nouveauProduit = Theme.boutonSecondaire("Nouveau produit");
        JButton publier = Theme.bouton("Publier une offre");
        JButton prix = Theme.boutonSecondaire("Modifier le prix");
        JButton activer = Theme.boutonSecondaire("Activer / Désactiver");
        add(tableau.defilement(), BorderLayout.CENTER);
        add(barreBoutons(publier, nouveauProduit, prix, activer), BorderLayout.SOUTH);

        nouveauProduit.addActionListener(e -> nouveauProduit());
        publier.addActionListener(e -> publier(null));
        prix.addActionListener(e -> modifierPrix());
        activer.addActionListener(e -> basculer());
    }

    @Override
    public void rafraichir() {
        Tache.lancer(this, catalogueService::mesOffres, tableau::remplir);
    }

    private void nouveauProduit() {
        Tache.lancer(this, catalogueService::listerCategories, categories -> {
            JTextField nom = new JTextField(24);
            JTextField marque = new JTextField(24);
            JTextField description = new JTextField(24);
            JComboBox<Categorie> categorie = new JComboBox<>(categories.toArray(new Categorie[0]));
            JTextField attributs = new JTextField("couleur=rouge; taille=M", 24);
            JPanel p = new Formulaire()
                    .ajouter("nom", "Nom", nom)
                    .ajouter("marque", "Marque", marque)
                    .ajouter("description", "Description", description)
                    .ajouter("categorie", "Catégorie", categorie)
                    .ajouter("attributs", "Attributs (nom=valeur; ...)", attributs)
                    .panneau();
            if (JOptionPane.showConfirmDialog(this, p, "Nouveau produit", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE) != JOptionPane.OK_OPTION) {
                return;
            }
            Categorie cat = (Categorie) categorie.getSelectedItem();
            Map<String, String> attr = lireAttributs(attributs.getText());
            Tache.lancer(this, () -> catalogueService.creerProduit(nom.getText(), description.getText(), marque.getText(),
                    cat == null ? null : cat.getId(), attr), produit -> {
                if (Messages.confirmer(this, "Produit créé. Publier une offre pour « " + produit.getNom() + " » maintenant ?")) {
                    publier(produit);
                }
            });
        });
    }

    private void publier(Produit choisi) {
        JTextField recherche = new JTextField(18);
        JComboBox<Produit> produits = new JComboBox<>();
        if (choisi != null) {
            produits.addItem(choisi);
        }
        JButton chercher = Theme.boutonSecondaire("Chercher");
        chercher.addActionListener(e -> Tache.lancer(this, () -> catalogueService.listerProduits(recherche.getText(), 0), (List<Produit> liste) -> {
            produits.removeAllItems();
            for (Produit p : liste) {
                produits.addItem(p);
            }
        }));
        JPanel ligneRecherche = new JPanel(new BorderLayout(4, 0));
        ligneRecherche.add(recherche, BorderLayout.CENTER);
        ligneRecherche.add(chercher, BorderLayout.EAST);
        JTextField prix = new JTextField(12);
        JTextField stock = new JTextField("10", 12);
        JTextField seuil = new JTextField("3", 12);
        JComboBox<EtatOffre> etat = new JComboBox<>(EtatOffre.values());
        JPanel p = new Formulaire()
                .ajouter("recherche", "Rechercher un produit", ligneRecherche)
                .ajouter("produit", "Produit", produits)
                .ajouter("prix", "Prix (FCFA)", prix)
                .ajouter("stock", "Stock initial", stock)
                .ajouter("seuil", "Seuil d'alerte", seuil)
                .ajouter("etat", "État", (JComponent) etat)
                .panneau();
        if (JOptionPane.showConfirmDialog(this, p, "Publier une offre", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE) != JOptionPane.OK_OPTION) {
            return;
        }
        Produit produit = (Produit) produits.getSelectedItem();
        if (produit == null) {
            Messages.info(this, "Choisissez un produit");
            return;
        }
        Tache.lancer(this, () -> catalogueService.publierOffre(produit.getId(), nombre(prix.getText(), "prix"),
                entier(stock.getText(), "stock"), entier(seuil.getText(), "seuil"), (EtatOffre) etat.getSelectedItem()), o -> {
            Messages.info(this, "Offre publiée");
            rafraichir();
        });
    }

    private void modifierPrix() {
        Offre o = tableau.selection();
        if (o == null) {
            Messages.info(this, "Sélectionnez une offre");
            return;
        }
        String saisie = JOptionPane.showInputDialog(this, "Nouveau prix pour " + o.getProduitNom() + " :", o.getPrix().toPlainString());
        if (saisie != null) {
            Tache.executer(this, () -> catalogueService.modifierPrix(o.getId(), nombre(saisie, "prix")), this::rafraichir);
        }
    }

    private void basculer() {
        Offre o = tableau.selection();
        if (o == null) {
            Messages.info(this, "Sélectionnez une offre");
            return;
        }
        Tache.executer(this, () -> catalogueService.changerActivation(o.getId(), !o.isActive()), this::rafraichir);
    }

    static BigDecimal nombre(String texte, String champ) {
        try {
            return new BigDecimal(texte.trim().replace(" ", "").replace(',', '.'));
        } catch (NumberFormatException e) {
            throw new DonneeInvalideException(champ, "Saisissez un nombre valide");
        }
    }

    static int entier(String texte, String champ) {
        try {
            return Integer.parseInt(texte.trim());
        } catch (NumberFormatException e) {
            throw new DonneeInvalideException(champ, "Saisissez un nombre entier");
        }
    }

    private Map<String, String> lireAttributs(String texte) {
        Map<String, String> map = new LinkedHashMap<>();
        for (String morceau : texte.split(";")) {
            String[] cv = morceau.split("=");
            if (cv.length == 2) {
                map.put(cv[0].trim(), cv[1].trim());
            }
        }
        return map;
    }
}
