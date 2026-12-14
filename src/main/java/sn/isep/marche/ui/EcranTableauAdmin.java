package sn.isep.marche.ui;

import java.awt.BorderLayout;
import java.awt.GridLayout;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JPanel;
import sn.isep.marche.modele.Boutique;
import sn.isep.marche.service.ReleveService;
import sn.isep.marche.util.Format;

public class EcranTableauAdmin extends Ecran {

    private final ReleveService releveService = new ReleveService();
    private final Carte aValider = new Carte("Boutiques à valider", Theme.ACCENT);
    private final Carte mois = new Carte("Commissions du mois", Theme.PRIMAIRE);
    private final Carte total = new Carte("Commissions totales", Theme.BARRE);
    private final Tableau<Boutique> boutiques = new Tableau<>(
            new String[]{"Boutique", "Vendeur", "Demandée le"},
            Boutique::getNom, Boutique::getVendeurNom, b -> new DateAffichee(b.getDateCreation()));

    public EcranTableauAdmin(FenetrePrincipale fenetre) {
        super(fenetre, "Tableau de bord administrateur");
        JPanel cartes = new JPanel(new GridLayout(1, 3, 14, 0));
        cartes.setOpaque(false);
        cartes.add(aValider);
        cartes.add(mois);
        cartes.add(total);

        JPanel liste = new JPanel(new BorderLayout());
        liste.setBorder(BorderFactory.createTitledBorder("Demandes d'ouverture en attente"));
        liste.add(boutiques.defilement(), BorderLayout.CENTER);

        JButton moderer = Theme.bouton("Modérer les boutiques");
        moderer.addActionListener(e -> fenetre.afficher("boutiques"));

        JPanel centre = new JPanel(new BorderLayout(0, 14));
        centre.setOpaque(false);
        centre.add(cartes, BorderLayout.NORTH);
        centre.add(liste, BorderLayout.CENTER);
        centre.add(barreBoutons(moderer), BorderLayout.SOUTH);
        add(centre, BorderLayout.CENTER);
    }

    @Override
    @SuppressWarnings("unchecked")
    public void rafraichir() {
        Tache.lancer(this, releveService::tableauDeBordAdmin, (Map<String, Object> tdb) -> {
            List<Boutique> liste = (List<Boutique>) tdb.get("enAttente");
            aValider.valeur(String.valueOf(liste.size()));
            mois.valeur(Format.montant((BigDecimal) tdb.get("commissionsMois")));
            total.valeur(Format.montant((BigDecimal) tdb.get("commissionsTotal")));
            boutiques.remplir(liste);
        });
    }
}
