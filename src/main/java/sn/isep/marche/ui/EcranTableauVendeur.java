package sn.isep.marche.ui;

import java.awt.BorderLayout;
import java.awt.GridLayout;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JPanel;
import sn.isep.marche.modele.Offre;
import sn.isep.marche.service.ReleveService;
import sn.isep.marche.util.Format;

public class EcranTableauVendeur extends Ecran {

    private final ReleveService releveService = new ReleveService();
    private final Carte aTraiter = new Carte("Sous-commandes à traiter", Theme.ACCENT);
    private final Carte ca = new Carte("Chiffre d'affaires du mois", Theme.PRIMAIRE);
    private final Carte alertes = new Carte("Offres sous le seuil d'alerte", Theme.ERREUR);
    private final Tableau<Offre> sousSeuil = new Tableau<>(
            new String[]{"Produit", "État", "Disponible", "Seuil"},
            Offre::getProduitNom, o -> o.getEtat().name().toLowerCase(), Offre::getStockDisponible, Offre::getSeuilAlerte);

    public EcranTableauVendeur(FenetrePrincipale fenetre) {
        super(fenetre, "Tableau de bord vendeur");
        JPanel cartes = new JPanel(new GridLayout(1, 3, 14, 0));
        cartes.setOpaque(false);
        cartes.add(aTraiter);
        cartes.add(ca);
        cartes.add(alertes);

        JPanel liste = new JPanel(new BorderLayout());
        liste.setBorder(BorderFactory.createTitledBorder("Stocks à réapprovisionner"));
        liste.add(sousSeuil.defilement(), BorderLayout.CENTER);

        JButton voirSc = Theme.bouton("Traiter les sous-commandes");
        JButton voirStocks = Theme.boutonSecondaire("Gérer les stocks");
        voirSc.addActionListener(e -> fenetre.afficher("souscommandes"));
        voirStocks.addActionListener(e -> fenetre.afficher("stocks"));

        JPanel centre = new JPanel(new BorderLayout(0, 14));
        centre.setOpaque(false);
        centre.add(cartes, BorderLayout.NORTH);
        centre.add(liste, BorderLayout.CENTER);
        centre.add(barreBoutons(voirSc, voirStocks), BorderLayout.SOUTH);
        add(centre, BorderLayout.CENTER);
    }

    @Override
    @SuppressWarnings("unchecked")
    public void rafraichir() {
        Tache.lancer(this, releveService::tableauDeBordVendeur, (Map<String, Object> tdb) -> {
            aTraiter.valeur(String.valueOf(tdb.get("aTraiter")));
            ca.valeur(Format.montant((BigDecimal) tdb.get("caMois")));
            List<Offre> offres = (List<Offre>) tdb.get("sousSeuil");
            alertes.valeur(String.valueOf(offres.size()));
            sousSeuil.remplir(offres);
        });
    }
}
