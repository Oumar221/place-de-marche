package sn.isep.marche.ui;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.util.List;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import sn.isep.marche.modele.Adresse;
import sn.isep.marche.modele.Commande;
import sn.isep.marche.modele.LignePanier;
import sn.isep.marche.service.CommandeService;
import sn.isep.marche.service.CompteService;
import sn.isep.marche.service.PanierService;
import sn.isep.marche.util.Format;

public class EcranPanier extends Ecran {

    private final PanierService panierService = new PanierService();
    private final CommandeService commandeService = new CommandeService();
    private final CompteService compteService = new CompteService();
    private final Tableau<LignePanier> tableau = new Tableau<>(
            new String[]{"Produit", "Vendeur", "Prix unitaire", "Quantité", "Sous-total"},
            l -> l.getOffre().getProduitNom(), l -> l.getOffre().getBoutiqueNom(),
            l -> new Montant(l.getOffre().getPrix()), LignePanier::getQuantite, l -> new Montant(l.getSousTotal()));
    private final JLabel total = new JLabel();
    private final JComboBox<Adresse> adresses = new JComboBox<>();

    public EcranPanier(FenetrePrincipale fenetre) {
        super(fenetre, "Mon panier");
        JButton modifier = Theme.boutonSecondaire("Modifier la quantité");
        JButton retirer = Theme.boutonSecondaire("Retirer");
        JButton valider = Theme.bouton("Valider la commande");
        total.setFont(Theme.TITRE);

        JPanel bas = new JPanel(new BorderLayout(0, 8));
        bas.setOpaque(false);
        bas.add(barreBoutons(modifier, retirer), BorderLayout.NORTH);
        JPanel commande = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        commande.setOpaque(false);
        commande.add(new JLabel("Livraison :"));
        commande.add(adresses);
        commande.add(total);
        commande.add(valider);
        bas.add(commande, BorderLayout.SOUTH);

        add(tableau.defilement(), BorderLayout.CENTER);
        add(bas, BorderLayout.SOUTH);

        modifier.addActionListener(e -> modifier());
        retirer.addActionListener(e -> {
            LignePanier l = tableau.selection();
            if (l != null) {
                Tache.executer(this, () -> panierService.retirer(l.getOffre().getId()), this::rafraichir);
            }
        });
        valider.addActionListener(e -> valider());
    }

    @Override
    public void rafraichir() {
        Tache.lancer(this, panierService::contenu, lignes -> {
            tableau.remplir(lignes);
            total.setText("Total : " + Format.montant(panierService.total(lignes)));
        });
        Tache.lancer(this, compteService::mesAdresses, this::remplirAdresses);
    }

    private void remplirAdresses(List<Adresse> liste) {
        adresses.removeAllItems();
        for (Adresse a : liste) {
            adresses.addItem(a);
        }
    }

    private void modifier() {
        LignePanier l = tableau.selection();
        if (l == null) {
            Messages.info(this, "Sélectionnez une ligne");
            return;
        }
        String saisie = JOptionPane.showInputDialog(this, "Nouvelle quantité :", l.getQuantite());
        if (saisie == null) {
            return;
        }
        try {
            int q = Integer.parseInt(saisie.trim());
            Tache.executer(this, () -> panierService.modifier(l.getOffre().getId(), q), this::rafraichir);
        } catch (NumberFormatException ex) {
            Messages.info(this, "Saisissez un nombre entier");
        }
    }

    private void valider() {
        if (tableau.lignes().isEmpty()) {
            Messages.info(this, "Votre panier est vide");
            return;
        }
        Adresse a = (Adresse) adresses.getSelectedItem();
        if (a == null) {
            Messages.info(this, "Ajoutez d'abord une adresse de livraison dans « Mes adresses »");
            fenetre.afficher("adresses");
            return;
        }
        Tache.lancer(this, () -> commandeService.validerPanier(a.getId()), (Commande cmd) -> {
            Messages.info(this, "Commande n°" + cmd.getId() + " créée (" + cmd.getSousCommandes().size()
                    + " vendeur(s)) : " + Format.montant(cmd.getMontantTotal())
                    + "\nVous avez 15 minutes pour la payer.");
            fenetre.afficher("commandes");
        });
    }
}
