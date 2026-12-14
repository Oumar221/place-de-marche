package sn.isep.marche.ui;

import java.awt.BorderLayout;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.JTree;
import javax.swing.tree.DefaultMutableTreeNode;
import javax.swing.tree.DefaultTreeModel;
import sn.isep.marche.modele.Categorie;
import sn.isep.marche.service.CatalogueService;
import sn.isep.marche.service.CommissionService;
import sn.isep.marche.util.Format;

public class EcranCategories extends Ecran {

    private final CatalogueService catalogueService = new CatalogueService();
    private final CommissionService commissionService = new CommissionService();
    private final DefaultMutableTreeNode racine = new DefaultMutableTreeNode("Catégories");
    private final JTree arbre = new JTree(racine);
    private final JLabel tauxDefaut = new JLabel();

    public EcranCategories(FenetrePrincipale fenetre) {
        super(fenetre, "Catégories et commissions");
        JTextField nom = new JTextField(18);
        JTextField taux = new JTextField(8);
        Formulaire f = new Formulaire()
                .ajouter("nom", "Nom", nom)
                .ajouter("taux", "Taux de commission (%)", taux);
        JButton ajouter = Theme.bouton("Ajouter (sous la sélection)");
        JButton modifierTaux = Theme.boutonSecondaire("Modifier le taux");
        JButton modifierDefaut = Theme.boutonSecondaire("Taux par défaut");

        JPanel droite = new JPanel(new BorderLayout());
        droite.setBorder(BorderFactory.createTitledBorder("Nouvelle catégorie"));
        droite.add(f.panneau(), BorderLayout.NORTH);
        droite.add(barreBoutons(ajouter), BorderLayout.CENTER);
        JPanel bas = new JPanel(new BorderLayout());
        bas.add(tauxDefaut, BorderLayout.NORTH);
        bas.add(barreBoutons(modifierTaux, modifierDefaut), BorderLayout.SOUTH);
        droite.add(bas, BorderLayout.SOUTH);

        add(new JScrollPane(arbre), BorderLayout.CENTER);
        add(droite, BorderLayout.EAST);

        ajouter.addActionListener(e -> {
            Categorie parent = selection();
            Tache.lancer(this, f, () -> catalogueService.creerCategorie(nom.getText(),
                    parent == null ? null : parent.getId(), lireTaux(taux.getText())), c -> {
                nom.setText("");
                taux.setText("");
                rafraichir();
            });
        });
        modifierTaux.addActionListener(e -> {
            Categorie c = selection();
            if (c == null) {
                Messages.info(this, "Sélectionnez une catégorie");
                return;
            }
            String saisie = JOptionPane.showInputDialog(this, "Taux en % pour « " + c.getNom() + " » (vide pour aucun) :");
            if (saisie != null) {
                Tache.executer(this, () -> catalogueService.modifierTauxCategorie(c.getId(), lireTaux(saisie)), this::rafraichir);
            }
        });
        modifierDefaut.addActionListener(e -> {
            String saisie = JOptionPane.showInputDialog(this, "Taux par défaut de la plateforme en % :");
            if (saisie != null && !saisie.isBlank()) {
                Tache.executer(this, () -> commissionService.modifierTauxDefaut(lireTaux(saisie)), this::rafraichir);
            }
        });
    }

    @Override
    public void rafraichir() {
        Tache.lancer(this, catalogueService::arbreCategories, this::remplir);
        Tache.lancer(this, commissionService::lireTauxDefaut, t -> tauxDefaut.setText("Taux par défaut : " + Format.taux(t)));
    }

    private void remplir(List<Categorie> racines) {
        racine.removeAllChildren();
        for (Categorie c : racines) {
            racine.add(noeud(c));
        }
        ((DefaultTreeModel) arbre.getModel()).reload();
        for (int i = 0; i < arbre.getRowCount(); i++) {
            arbre.expandRow(i);
        }
    }

    private DefaultMutableTreeNode noeud(Categorie c) {
        DefaultMutableTreeNode affiche = new DefaultMutableTreeNode(c) {
            @Override
            public String toString() {
                return c.getNom() + (c.getTauxCommission() == null ? "" : "  (" + Format.taux(c.getTauxCommission()) + ")");
            }
        };
        for (Categorie enfant : c.getEnfants()) {
            affiche.add(noeud(enfant));
        }
        return affiche;
    }

    private Categorie selection() {
        Object o = arbre.getLastSelectedPathComponent();
        if (o instanceof DefaultMutableTreeNode n && n.getUserObject() instanceof Categorie c) {
            return c;
        }
        return null;
    }

    static BigDecimal lireTaux(String texte) {
        if (texte == null || texte.isBlank()) {
            return null;
        }
        return EcranOffres.nombre(texte, "taux").divide(BigDecimal.valueOf(100), 4, RoundingMode.HALF_UP);
    }
}
