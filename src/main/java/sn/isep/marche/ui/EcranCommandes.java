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
import sn.isep.marche.modele.Expedition;
import sn.isep.marche.modele.EvenementSuivi;
import sn.isep.marche.modele.StatutCommande;
import sn.isep.marche.modele.StatutSousCommande;
import sn.isep.marche.service.AvisService;
import sn.isep.marche.service.CommandeService;
import sn.isep.marche.service.LivraisonService;
import sn.isep.marche.service.PaiementService;
import sn.isep.marche.util.Format;

public class EcranCommandes extends Ecran {

    protected final CommandeService commandeService = new CommandeService();
    private final PaiementService paiementService = new PaiementService();
    private final LivraisonService livraisonService = new LivraisonService();
    private final AvisService avisService = new AvisService();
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
        JButton payer = Theme.bouton("Payer");
        JButton suivi = Theme.boutonSecondaire("Suivi des colis");
        JButton avis = Theme.boutonSecondaire("Donner un avis");
        JButton facture = Theme.boutonSecondaire("Imprimer la facture");
        JButton annuler = Theme.boutonDanger("Annuler");
        boutons = new JPanel(new java.awt.GridLayout(2, 3, 6, 6));
        boutons.setOpaque(false);
        boutons.add(payer);
        boutons.add(suivi);
        boutons.add(avis);
        boutons.add(facture);
        boutons.add(annuler);
        payer.addActionListener(e -> payer());
        suivi.addActionListener(e -> suivi());
        avis.addActionListener(e -> donnerAvis());
        facture.addActionListener(e -> facture());

        JPanel droite = new JPanel(new BorderLayout(0, 8));
        droite.setOpaque(false);
        droite.add(new JScrollPane(detail), BorderLayout.CENTER);
        droite.add(boutons, BorderLayout.SOUTH);

        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, tableau.defilement(), droite);
        split.setResizeWeight(0.45);
        split.setDividerLocation(430);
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
            if (!liste.isEmpty()) {
                tableau.table().setRowSelectionInterval(0, 0);
            }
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

    private void payer() {
        if (courante == null) {
            Messages.info(this, "Sélectionnez une commande");
            return;
        }
        if (courante.getStatut() != StatutCommande.EN_ATTENTE) {
            Messages.info(this, "Cette commande n'est pas en attente de paiement");
            return;
        }
        if (!Messages.confirmer(this, "Payer " + Format.montant(courante.getMontantTotal()) + " (passerelle en mode test) ?")) {
            return;
        }
        long id = courante.getId();
        Tache.lancer(this, () -> paiementService.payer(id), cmd -> {
            Messages.info(this, "Paiement accepté. Les vendeurs vont préparer votre commande.");
            rafraichir();
        });
    }

    private void suivi() {
        if (courante == null) {
            Messages.info(this, "Sélectionnez une commande");
            return;
        }
        Tache.lancer(this, () -> livraisonService.suiviCommande(courante.getId()), liste -> {
            if (liste.isEmpty()) {
                Messages.info(this, "Aucun colis expédié pour le moment");
                return;
            }
            StringBuilder sb = new StringBuilder();
            for (Expedition e : liste) {
                sb.append("Colis ").append(e.getNumeroSuivi()).append(" — ").append(e.getBoutiqueNom())
                        .append(" (").append(e.getTransporteur()).append(")\n");
                for (EvenementSuivi ev : e.getEvenements()) {
                    sb.append("   ").append(Format.dateHeure(ev.getDate())).append("  ").append(ev.getStatut())
                            .append("  ").append(ev.getCommentaire() == null ? "" : ev.getCommentaire()).append('\n');
                }
                sb.append('\n');
            }
            javax.swing.JTextArea zone = new javax.swing.JTextArea(sb.toString(), 14, 60);
            zone.setEditable(false);
            zone.setFont(new java.awt.Font("Monospaced", java.awt.Font.PLAIN, 12));
            javax.swing.JOptionPane.showMessageDialog(this, new JScrollPane(zone), "Suivi des colis", javax.swing.JOptionPane.PLAIN_MESSAGE);
        });
    }

    private void donnerAvis() {
        if (courante == null) {
            Messages.info(this, "Sélectionnez une commande");
            return;
        }
        java.util.List<LigneCommande> livrees = new java.util.ArrayList<>();
        for (SousCommande sc : courante.getSousCommandes()) {
            if (sc.getStatut() == StatutSousCommande.LIVREE) {
                livrees.addAll(sc.getLignes());
            }
        }
        if (livrees.isEmpty()) {
            Messages.info(this, "Vous pourrez donner un avis une fois un colis livré");
            return;
        }
        javax.swing.JComboBox<String> articles = new javax.swing.JComboBox<>();
        for (LigneCommande l : livrees) {
            articles.addItem(l.getProduitNom());
        }
        javax.swing.JSpinner note = new javax.swing.JSpinner(new javax.swing.SpinnerNumberModel(5, 1, 5, 1));
        javax.swing.JTextField commentaire = new javax.swing.JTextField(26);
        JPanel p = new Formulaire().ajouter("article", "Article", articles).ajouter("note", "Note (1 à 5)", note)
                .ajouter("commentaire", "Commentaire", commentaire).panneau();
        if (javax.swing.JOptionPane.showConfirmDialog(this, p, "Donner un avis", javax.swing.JOptionPane.OK_CANCEL_OPTION,
                javax.swing.JOptionPane.PLAIN_MESSAGE) != javax.swing.JOptionPane.OK_OPTION) {
            return;
        }
        LigneCommande l = livrees.get(articles.getSelectedIndex());
        Tache.lancer(this, () -> avisService.laisserAvis(l.getId(), (Integer) note.getValue(), commentaire.getText()),
                a -> Messages.info(this, "Merci pour votre avis !"));
    }

    private void facture() {
        if (courante == null) {
            Messages.info(this, "Sélectionnez une commande");
            return;
        }
        Commande cmd = courante;
        Tache.lancer(this, () -> commandeService.adresse(cmd.getAdresseId()), a -> ApercuImpression.afficher(this, Documents.facture(cmd, a)));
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
