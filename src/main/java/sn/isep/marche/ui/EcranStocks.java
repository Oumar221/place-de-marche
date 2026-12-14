package sn.isep.marche.ui;

import java.awt.BorderLayout;
import java.awt.GridLayout;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JPanel;
import javax.swing.JTextField;
import sn.isep.marche.modele.MouvementStock;
import sn.isep.marche.modele.Offre;
import sn.isep.marche.modele.TypeMouvement;
import sn.isep.marche.service.CatalogueService;
import sn.isep.marche.service.StockService;

public class EcranStocks extends Ecran {

    private final CatalogueService catalogueService = new CatalogueService();
    private final StockService stockService = new StockService();
    private final Tableau<Offre> offres = new Tableau<>(
            new String[]{"Produit", "État", "Stock physique", "Réservé", "Disponible", "Seuil", "Alerte"},
            Offre::getProduitNom, o -> o.getEtat().name().toLowerCase(), Offre::getStockPhysique,
            Offre::getStockReserve, Offre::getStockDisponible, Offre::getSeuilAlerte, o -> o.sousSeuil() ? "STOCK BAS" : "");
    private final Tableau<MouvementStock> mouvements = new Tableau<>(
            new String[]{"Date", "Type", "Quantité", "Commentaire"},
            m -> new DateAffichee(m.getDate()), m -> m.getType().name(), MouvementStock::getQuantite,
            m -> m.getCommentaire() == null ? "" : m.getCommentaire());

    public EcranStocks(FenetrePrincipale fenetre) {
        super(fenetre, "Gestion des stocks");
        JComboBox<TypeMouvement> type = new JComboBox<>(new TypeMouvement[]{TypeMouvement.ENTREE, TypeMouvement.SORTIE, TypeMouvement.AJUSTEMENT});
        JTextField quantite = new JTextField(8);
        JTextField commentaire = new JTextField(16);
        Formulaire f = new Formulaire()
                .ajouter("type", "Mouvement", type)
                .ajouter("quantite", "Quantité", quantite)
                .ajouter("commentaire", "Commentaire", commentaire);
        JButton appliquer = Theme.bouton("Appliquer");
        JPanel formulaire = new JPanel(new BorderLayout());
        formulaire.setBorder(BorderFactory.createTitledBorder("Mouvement sur l'offre sélectionnée"));
        formulaire.add(f.panneau(), BorderLayout.CENTER);
        formulaire.add(barreBoutons(appliquer), BorderLayout.SOUTH);

        JPanel historique = new JPanel(new BorderLayout());
        historique.setBorder(BorderFactory.createTitledBorder("Historique des mouvements"));
        historique.add(mouvements.defilement(), BorderLayout.CENTER);

        JPanel bas = new JPanel(new GridLayout(1, 2, 10, 0));
        bas.setOpaque(false);
        bas.add(formulaire);
        bas.add(historique);

        JPanel centre = new JPanel(new GridLayout(2, 1, 0, 10));
        centre.setOpaque(false);
        centre.add(offres.defilement());
        centre.add(bas);
        add(centre, BorderLayout.CENTER);

        offres.table().getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                chargerHistorique();
            }
        });
        appliquer.addActionListener(e -> {
            Offre o = offres.selection();
            if (o == null) {
                Messages.info(this, "Sélectionnez une offre");
                return;
            }
            Tache.lancer(this, f, () -> stockService.ajuster(o.getId(), (TypeMouvement) type.getSelectedItem(),
                    EcranOffres.entier(quantite.getText(), "quantite"), commentaire.getText()), maj -> {
                quantite.setText("");
                commentaire.setText("");
                if (maj.sousSeuil()) {
                    Messages.info(this, "Attention : le stock de « " + maj.getProduitNom() + " » est sous le seuil d'alerte");
                }
                rafraichir();
            });
        });
    }

    @Override
    public void rafraichir() {
        Tache.lancer(this, catalogueService::mesOffres, offres::remplir);
        mouvements.remplir(java.util.List.of());
    }

    private void chargerHistorique() {
        Offre o = offres.selection();
        if (o != null) {
            Tache.lancer(this, () -> stockService.historique(o.getId()), mouvements::remplir);
        }
    }
}
