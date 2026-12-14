package sn.isep.marche.ui;

import java.awt.BorderLayout;
import javax.swing.JButton;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTextArea;
import sn.isep.marche.modele.LigneCommande;
import sn.isep.marche.modele.SousCommande;
import sn.isep.marche.modele.StatutSousCommande;
import sn.isep.marche.service.CommandeService;
import sn.isep.marche.util.Format;

public class EcranSousCommandes extends Ecran {

    protected final CommandeService commandeService = new CommandeService();
    protected final Tableau<SousCommande> tableau = new Tableau<>(
            new String[]{"N°", "Commande", "Statut", "Montant"},
            SousCommande::getId, SousCommande::getCommandeId, sc -> sc.getStatut().name(), sc -> new Montant(sc.getMontant()));
    protected final JTextArea detail = new JTextArea();
    protected final JPanel boutons;

    public EcranSousCommandes(FenetrePrincipale fenetre) {
        super(fenetre, "Mes sous-commandes");
        detail.setEditable(false);
        detail.setFont(new java.awt.Font("Monospaced", java.awt.Font.PLAIN, 12));
        JButton preparer = Theme.bouton("Passer en préparation");
        boutons = barreBoutons(preparer);
        JPanel droite = new JPanel(new BorderLayout(0, 8));
        droite.setOpaque(false);
        droite.add(new JScrollPane(detail), BorderLayout.CENTER);
        droite.add(boutons, BorderLayout.SOUTH);
        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, tableau.defilement(), droite);
        split.setResizeWeight(0.5);
        add(split, BorderLayout.CENTER);

        tableau.table().getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                afficherDetail();
            }
        });
        preparer.addActionListener(e -> changerStatut(StatutSousCommande.EN_PREPARATION));
    }

    @Override
    public void rafraichir() {
        Tache.lancer(this, commandeService::sousCommandesVendeur, liste -> {
            tableau.remplir(liste);
            detail.setText("");
        });
    }

    protected void afficherDetail() {
        SousCommande sc = tableau.selection();
        if (sc == null) {
            return;
        }
        StringBuilder sb = new StringBuilder();
        sb.append("Sous-commande n°").append(sc.getId()).append(" (commande n°").append(sc.getCommandeId()).append(")\n");
        sb.append("Statut : ").append(sc.getStatut()).append("\n\n");
        for (LigneCommande l : sc.getLignes()) {
            sb.append(String.format("%-28s %3d x %-14s commission %s%n", l.getProduitNom(), l.getQuantite(),
                    Format.montant(l.getPrixUnitaire()), Format.montant(l.getCommission())));
        }
        sb.append("\nMontant : ").append(Format.montant(sc.getMontant()));
        detail.setText(sb.toString());
    }

    protected void changerStatut(StatutSousCommande statut) {
        SousCommande sc = tableau.selection();
        if (sc == null) {
            Messages.info(this, "Sélectionnez une sous-commande");
            return;
        }
        Tache.executer(this, () -> commandeService.changerStatutSousCommande(sc.getId(), statut), this::rafraichir);
    }
}
