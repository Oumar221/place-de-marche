package sn.isep.marche.ui;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.math.BigDecimal;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import sn.isep.marche.modele.Boutique;
import sn.isep.marche.modele.StatutBoutique;
import sn.isep.marche.service.BoutiqueService;
import sn.isep.marche.util.Format;

public class EcranAdminBoutiques extends Ecran {

    private final BoutiqueService boutiqueService = new BoutiqueService();
    private final Tableau<Boutique> tableau = new Tableau<>(
            new String[]{"Boutique", "Vendeur", "Statut", "Taux propre", "Créée le"},
            Boutique::getNom, Boutique::getVendeurNom, b -> b.getStatut().name(),
            b -> b.getTauxCommission() == null ? "-" : Format.taux(b.getTauxCommission()), b -> new DateAffichee(b.getDateCreation()));
    private final JComboBox<String> filtre = new JComboBox<>(new String[]{"Toutes", "EN_ATTENTE", "VALIDEE", "SUSPENDUE"});

    public EcranAdminBoutiques(FenetrePrincipale fenetre) {
        super(fenetre, "Modération des boutiques");
        JButton valider = Theme.bouton("Valider");
        JButton suspendre = Theme.boutonDanger("Suspendre");
        JButton reactiver = Theme.boutonSecondaire("Réactiver");
        JButton taux = Theme.boutonSecondaire("Taux de commission");

        JPanel haut = new JPanel(new FlowLayout(FlowLayout.LEFT));
        haut.setOpaque(false);
        haut.add(new JLabel("Statut :"));
        haut.add(filtre);

        JPanel centre = new JPanel(new BorderLayout(0, 8));
        centre.setOpaque(false);
        centre.add(haut, BorderLayout.NORTH);
        centre.add(tableau.defilement(), BorderLayout.CENTER);
        centre.add(barreBoutons(valider, suspendre, reactiver, taux), BorderLayout.SOUTH);
        add(centre, BorderLayout.CENTER);

        filtre.addActionListener(e -> rafraichir());
        valider.addActionListener(e -> agir(b -> boutiqueService.valider(b.getId()), null));
        suspendre.addActionListener(e -> agir(b -> boutiqueService.suspendre(b.getId()),
                "Suspendre la boutique ? Toutes ses offres seront désactivées."));
        reactiver.addActionListener(e -> agir(b -> boutiqueService.reactiver(b.getId()), null));
        taux.addActionListener(e -> modifierTaux());
    }

    @Override
    public void rafraichir() {
        String choix = (String) filtre.getSelectedItem();
        StatutBoutique statut = "Toutes".equals(choix) ? null : StatutBoutique.valueOf(choix);
        Tache.lancer(this, () -> boutiqueService.lister(statut), tableau::remplir);
    }

    private void agir(java.util.function.Consumer<Boutique> action, String confirmation) {
        Boutique b = tableau.selection();
        if (b == null) {
            Messages.info(this, "Sélectionnez une boutique");
            return;
        }
        if (confirmation != null && !Messages.confirmer(this, confirmation)) {
            return;
        }
        Tache.executer(this, () -> action.accept(b), this::rafraichir);
    }

    private void modifierTaux() {
        Boutique b = tableau.selection();
        if (b == null) {
            Messages.info(this, "Sélectionnez une boutique");
            return;
        }
        String saisie = JOptionPane.showInputDialog(this, "Taux propre en % (vide pour aucun) :",
                b.getTauxCommission() == null ? "" : b.getTauxCommission().multiply(BigDecimal.valueOf(100)).stripTrailingZeros().toPlainString());
        if (saisie == null) {
            return;
        }
        Tache.executer(this, () -> boutiqueService.modifierTaux(b.getId(), EcranCategories.lireTaux(saisie)), this::rafraichir);
    }
}
