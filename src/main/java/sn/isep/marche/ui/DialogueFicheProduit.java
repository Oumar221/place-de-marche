package sn.isep.marche.ui;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTextArea;
import javax.swing.SpinnerNumberModel;
import sn.isep.marche.modele.AttributProduit;
import sn.isep.marche.modele.Avis;
import sn.isep.marche.modele.Offre;
import sn.isep.marche.modele.Produit;
import sn.isep.marche.modele.Role;
import sn.isep.marche.service.AvisService;
import sn.isep.marche.service.CatalogueService;
import sn.isep.marche.service.PanierService;
import sn.isep.marche.service.Session;

public class DialogueFicheProduit extends JDialog {

    private final CatalogueService catalogueService = new CatalogueService();
    private final PanierService panierService = new PanierService();
    private final AvisService avisService = new AvisService();
    private final FenetrePrincipale fenetre;
    private final Tableau<Offre> offres = new Tableau<>(
            new String[]{"Vendeur", "État", "Prix", "Disponible", "Note"},
            Offre::getBoutiqueNom, o -> o.getEtat().name().toLowerCase(), o -> new Montant(o.getPrix()),
            Offre::getStockDisponible, o -> o.getNoteMoyenne() == 0 ? "-" : String.format("%.1f / 5", o.getNoteMoyenne()));
    private final JLabel titre = Theme.titre("");
    private final JTextArea description = new JTextArea(5, 40);
    private final long produitId;
    private java.util.Map<Long, java.util.List<Avis>> avisParOffre = new java.util.HashMap<>();

    public DialogueFicheProduit(FenetrePrincipale fenetre, long produitId) {
        super(fenetre, "Fiche produit", true);
        this.fenetre = fenetre;
        this.produitId = produitId;
        description.setEditable(false);
        description.setLineWrap(true);
        description.setWrapStyleWord(true);

        JSpinner quantite = new JSpinner(new SpinnerNumberModel(1, 1, 999, 1));
        JButton ajouter = Theme.bouton("Ajouter au panier");
        JButton fermer = Theme.boutonSecondaire("Fermer");

        JPanel haut = new JPanel(new BorderLayout());
        haut.add(titre, BorderLayout.NORTH);
        haut.add(new JScrollPane(description), BorderLayout.CENTER);

        JPanel bas = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        bas.add(new JLabel("Quantité :"));
        bas.add(quantite);
        bas.add(ajouter);
        bas.add(fermer);

        JPanel contenu = new JPanel(new BorderLayout(0, 10));
        contenu.setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));
        contenu.add(haut, BorderLayout.NORTH);
        contenu.add(offres.defilement(), BorderLayout.CENTER);
        contenu.add(bas, BorderLayout.SOUTH);
        add(contenu);

        fermer.addActionListener(e -> dispose());
        ajouter.addActionListener(e -> ajouterAuPanier((Integer) quantite.getValue()));
        setSize(760, 520);
        setLocationRelativeTo(fenetre);
        charger();
    }

    private void charger() {
        Tache.lancer(this, () -> {
            Produit p = catalogueService.ficheProduit(produitId);
            java.util.Map<Long, java.util.List<Avis>> avis = new java.util.HashMap<>();
            for (Offre o : p.getOffres()) {
                avis.put(o.getId(), avisService.avisOffre(o.getId()));
            }
            avisParOffre = avis;
            return p;
        }, this::afficher);
    }

    private void afficher(Produit p) {
        titre.setText(p.getNom());
        StringBuilder sb = new StringBuilder();
        sb.append("Marque : ").append(p.getMarque() == null ? "-" : p.getMarque()).append('\n');
        sb.append("Catégorie : ").append(p.getCategorieNom()).append('\n');
        for (AttributProduit a : p.getAttributs()) {
            sb.append(a.getNom()).append(" : ").append(a.getValeur()).append('\n');
        }
        if (p.getDescription() != null) {
            sb.append('\n').append(p.getDescription()).append('\n');
        }
        for (Offre o : p.getOffres()) {
            for (Avis a : avisParOffre.getOrDefault(o.getId(), java.util.List.of())) {
                sb.append("\n★ ").append(a.getNote()).append("/5 — ").append(a.getClientNom()).append(" (").append(o.getBoutiqueNom())
                        .append(") : ").append(a.getCommentaire() == null ? "" : a.getCommentaire());
            }
        }
        description.setText(sb.toString());
        description.setCaretPosition(0);
        offres.remplir(p.getOffres());
    }

    private void ajouterAuPanier(int quantite) {
        Offre o = offres.selection();
        if (o == null) {
            Messages.info(this, "Choisissez une offre (un vendeur) dans le tableau");
            return;
        }
        if (!fenetre.exigerConnexion()) {
            return;
        }
        if (Session.utilisateur().getRole() != Role.CLIENT) {
            Messages.info(this, "Seul un compte client peut acheter");
            return;
        }
        Tache.executer(this, () -> panierService.ajouter(o.getId(), quantite), () -> {
            Messages.info(this, quantite + " × " + o.getProduitNom() + " ajouté(s) au panier");
            charger();
        });
    }
}
