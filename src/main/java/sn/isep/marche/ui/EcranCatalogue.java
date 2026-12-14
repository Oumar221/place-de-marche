package sn.isep.marche.ui;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import sn.isep.marche.modele.Produit;
import sn.isep.marche.service.CatalogueService;

public class EcranCatalogue extends Ecran {

    private final CatalogueService catalogueService = new CatalogueService();
    private final Tableau<Produit> tableau = new Tableau<>(
            new String[]{"Produit", "Marque", "Catégorie"},
            Produit::getNom, p -> p.getMarque() == null ? "" : p.getMarque(), Produit::getCategorieNom);
    private final JTextField recherche = new JTextField(24);
    private final JLabel infoPage = new JLabel();
    private int page;
    private int total;

    public EcranCatalogue(FenetrePrincipale fenetre) {
        super(fenetre, "Catalogue");
        JButton chercher = Theme.bouton("Rechercher");
        JButton fiche = Theme.boutonSecondaire("Voir la fiche");
        JButton precedent = Theme.boutonSecondaire("< Précédent");
        JButton suivant = Theme.boutonSecondaire("Suivant >");

        JPanel haut = new JPanel(new FlowLayout(FlowLayout.LEFT));
        haut.setOpaque(false);
        haut.add(new JLabel("Rechercher :"));
        haut.add(recherche);
        haut.add(chercher);

        JPanel bas = new JPanel(new BorderLayout());
        bas.setOpaque(false);
        bas.add(barreBoutons(fiche), BorderLayout.WEST);
        JPanel pagination = barreBoutons(precedent, suivant);
        pagination.add(infoPage);
        bas.add(pagination, BorderLayout.EAST);

        JPanel centre = new JPanel(new BorderLayout(0, 8));
        centre.setOpaque(false);
        centre.add(haut, BorderLayout.NORTH);
        centre.add(tableau.defilement(), BorderLayout.CENTER);
        centre.add(bas, BorderLayout.SOUTH);
        add(centre, BorderLayout.CENTER);

        chercher.addActionListener(e -> {
            page = 0;
            rafraichir();
        });
        recherche.addActionListener(e -> {
            page = 0;
            rafraichir();
        });
        precedent.addActionListener(e -> {
            if (page > 0) {
                page--;
                rafraichir();
            }
        });
        suivant.addActionListener(e -> {
            if ((page + 1) * CatalogueService.TAILLE_PAGE < total) {
                page++;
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

    @Override
    public void rafraichir() {
        String texte = recherche.getText();
        Tache.lancer(this, () -> {
            total = catalogueService.compterProduits(texte);
            return catalogueService.listerProduits(texte, page);
        }, liste -> {
            tableau.remplir(liste);
            int pages = Math.max(1, (total + CatalogueService.TAILLE_PAGE - 1) / CatalogueService.TAILLE_PAGE);
            infoPage.setText("Page " + (page + 1) + " / " + pages + " — " + total + " produit(s)");
        });
    }

    private void ouvrirFiche() {
        Produit p = tableau.selection();
        if (p == null) {
            Messages.info(this, "Sélectionnez un produit");
            return;
        }
        new DialogueFicheProduit(fenetre, p.getId()).setVisible(true);
    }
}
