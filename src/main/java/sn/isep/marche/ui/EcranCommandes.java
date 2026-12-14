package sn.isep.marche.ui;

import java.awt.BorderLayout;
import javax.swing.JButton;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTextArea;
import sn.isep.marche.modele.Commande;
import sn.isep.marche.modele.LigneCommande;
import sn.isep.marche.modele.SousCommande;
import sn.isep.marche.service.CommandeService;
import sn.isep.marche.util.Format;

public class EcranCommandes extends Ecran {

    protected final CommandeService commandeService = new CommandeService();
    protected final Tableau<Commande> tableau = new Tableau<>(
            new String[]{"N°", "Date", "Statut", "Total"},
            Commande::getId, c -> new DateAffichee(c.getDateCreation()), c -> c.getStatut().name(), c -> new Montant(c.getMontantTotal()));
    protected final JTextArea detail = new JTextArea();
    protected final JPanel boutons;
    protected Commande courante;

    public EcranCommandes(FenetrePrincipale fenetre) {
        super(fenetre, "Mes commandes");
        detail.setEditable(false);
        detail.setFont(new java.awt.Font("Monospaced", java.awt.Font.PLAIN, 12));
        JButton annuler = Theme.boutonDanger("Annuler la commande");
        boutons = barreBoutons(annuler);

        JPanel droite = new JPanel(new BorderLayout(0, 8));
        droite.setOpaque(false);
        droite.add(new JScrollPane(detail), BorderLayout.CENTER);
        droite.add(boutons, BorderLayout.SOUTH);

        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, tableau.defilement(), droite);
        split.setResizeWeight(0.45);
        add(split, BorderLayout.CENTER);

        tableau.table().getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                chargerDetail();
            }
        });
        annuler.addActionListener(e -> annuler());
    }

    @Override
    public void rafraichir() {
        Tache.lancer(this, commandeService::mesCommandes, liste -> {
            tableau.remplir(liste);
            detail.setText("");
            courante = null;
        });
    }

    protected void chargerDetail() {
        Commande c = tableau.selection();
        if (c == null) {
            return;
        }
        Tache.lancer(this, () -> commandeService.detail(c.getId()), cmd -> {
            courante = cmd;
            detail.setText(texteDetail(cmd));
            detail.setCaretPosition(0);
        });
    }

    protected String texteDetail(Commande cmd) {
        StringBuilder sb = new StringBuilder();
        sb.append("Commande n°").append(cmd.getId()).append(" du ").append(Format.dateHeure(cmd.getDateCreation())).append('\n');
        sb.append("Statut : ").append(cmd.getStatut()).append('\n');
        sb.append("Total  : ").append(Format.montant(cmd.getMontantTotal())).append("\n\n");
        for (SousCommande sc : cmd.getSousCommandes()) {
            sb.append("— ").append(sc.getBoutiqueNom()).append(" [").append(sc.getStatut()).append("] ")
                    .append(Format.montant(sc.getMontant())).append('\n');
            for (LigneCommande l : sc.getLignes()) {
                sb.append(String.format("    %-28s %3d x %s%n", l.getProduitNom(), l.getQuantite(), Format.montant(l.getPrixUnitaire())));
            }
            sb.append('\n');
        }
        return sb.toString();
    }

    private void annuler() {
        if (courante == null) {
            Messages.info(this, "Sélectionnez une commande");
            return;
        }
        if (!Messages.confirmer(this, "Annuler la commande n°" + courante.getId() + " ? Cette action est définitive.")) {
            return;
        }
        Tache.lancer(this, () -> commandeService.annuler(courante.getId()), cmd -> {
            Messages.info(this, "Commande annulée (" + cmd.getStatut() + ")");
            rafraichir();
        });
    }
}
