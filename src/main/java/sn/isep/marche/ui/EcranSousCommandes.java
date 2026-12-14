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
import sn.isep.marche.modele.Commande;
import sn.isep.marche.modele.EvenementSuivi;
import sn.isep.marche.modele.Expedition;
import sn.isep.marche.service.CommandeService;
import sn.isep.marche.service.LivraisonService;
import sn.isep.marche.util.Format;

public class EcranSousCommandes extends Ecran {

    protected final CommandeService commandeService = new CommandeService();
    private final LivraisonService livraisonService = new LivraisonService();
    protected final Tableau<SousCommande> tableau = new Tableau<>(
            new String[]{"N°", "Commande", "Statut", "Montant"},
            SousCommande::getId, SousCommande::getCommandeId, sc -> sc.getStatut().name(), sc -> new Montant(sc.getMontant()));
    protected final JTextArea detail = new JTextArea();
    protected final JPanel boutons;

    public EcranSousCommandes(FenetrePrincipale fenetre) {
        super(fenetre, "Mes sous-commandes");
        detail.setEditable(false);
        detail.setFont(new java.awt.Font("Monospaced", java.awt.Font.PLAIN, 12));
        JButton preparer = Theme.boutonSecondaire("Passer en préparation");
        JButton expedier = Theme.bouton("Créer l'expédition");
        JButton avancer = Theme.bouton("Expédier / suivi transporteur");
        JButton bon = Theme.boutonSecondaire("Bon de préparation");
        JButton etiquette = Theme.boutonSecondaire("Étiquette");
        boutons = new JPanel(new java.awt.GridLayout(2, 3, 6, 6));
        boutons.setOpaque(false);
        boutons.add(preparer);
        boutons.add(expedier);
        boutons.add(avancer);
        boutons.add(bon);
        boutons.add(etiquette);
        expedier.addActionListener(e -> avecSelection(sc -> Tache.lancer(this, () -> livraisonService.creerExpedition(sc.getId()), ex -> {
            Messages.info(this, "Expédition créée : n° de suivi " + ex.getNumeroSuivi());
            rafraichir();
        })));
        avancer.addActionListener(e -> avecSelection(sc -> Tache.lancer(this, () -> livraisonService.avancerSuivi(sc.getId()), ex -> {
            EvenementSuivi ev = ex.getEvenements().get(ex.getEvenements().size() - 1);
            Messages.info(this, "Suivi " + ex.getNumeroSuivi() + " : " + ev.getStatut() + "\n" + ev.getCommentaire());
            rafraichir();
        })));
        bon.addActionListener(e -> avecSelection(sc -> Tache.lancer(this, () -> commandeService.commandePourVendeur(sc.getId()),
                cmd -> Tache.lancer(this, () -> commandeService.adresse(cmd.getAdresseId()),
                        a -> ApercuImpression.afficher(this, Documents.bonPreparation(cmd, a))))));
        etiquette.addActionListener(e -> avecSelection(this::imprimerEtiquette));
        JPanel droite = new JPanel(new BorderLayout(0, 8));
        droite.setOpaque(false);
        droite.add(new JScrollPane(detail), BorderLayout.CENTER);
        droite.add(boutons, BorderLayout.SOUTH);
        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, tableau.defilement(), droite);
        split.setResizeWeight(0.5);
        split.setDividerLocation(430);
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
            if (!liste.isEmpty()) {
                tableau.table().setRowSelectionInterval(0, 0);
            }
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

    private void avecSelection(java.util.function.Consumer<SousCommande> action) {
        SousCommande sc = tableau.selection();
        if (sc == null) {
            Messages.info(this, "Sélectionnez une sous-commande");
            return;
        }
        action.accept(sc);
    }

    private void imprimerEtiquette(SousCommande sc) {
        Tache.lancer(this, () -> {
            Expedition ex = livraisonService.expedition(sc.getId());
            if (ex == null) {
                throw new sn.isep.marche.modele.DonneeInvalideException("Créez d'abord l'expédition");
            }
            Commande cmd = commandeService.commandePourVendeur(sc.getId());
            return new Object[]{cmd, commandeService.adresse(cmd.getAdresseId()), ex};
        }, t -> ApercuImpression.afficher(this, Documents.etiquette((Commande) t[0], (sn.isep.marche.modele.Adresse) t[1], (Expedition) t[2])));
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
