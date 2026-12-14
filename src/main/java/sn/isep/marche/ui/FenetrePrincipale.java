package sn.isep.marche.ui;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Function;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import sn.isep.marche.modele.Role;
import sn.isep.marche.modele.Utilisateur;
import sn.isep.marche.service.CompteService;
import sn.isep.marche.service.Session;

public class FenetrePrincipale extends JFrame {

    private final CardLayout cartes = new CardLayout();
    private final JPanel centre = new JPanel(cartes);
    private final JPanel menu = new JPanel();
    private final JLabel utilisateur = new JLabel();
    private final JButton boutonCompte = Theme.boutonSecondaire("Se connecter");
    private final Map<String, Ecran> ecrans = new LinkedHashMap<>();
    private final Map<String, JButton> boutonsMenu = new LinkedHashMap<>();
    private final CompteService compteService = new CompteService();

    public FenetrePrincipale() {
        super("Place de marché multi-vendeurs");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(1200, 760);
        setMinimumSize(new Dimension(1000, 640));
        setLocationRelativeTo(null);

        JPanel haut = new JPanel(new BorderLayout());
        haut.setBackground(Theme.PRIMAIRE);
        haut.setBorder(BorderFactory.createEmptyBorder(10, 18, 10, 18));
        JLabel logo = new JLabel("Place de marché");
        logo.setFont(Theme.TITRE);
        logo.setForeground(Color.WHITE);
        haut.add(logo, BorderLayout.WEST);
        JPanel droite = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        droite.setOpaque(false);
        utilisateur.setForeground(Color.WHITE);
        droite.add(utilisateur);
        droite.add(boutonCompte);
        haut.add(droite, BorderLayout.EAST);
        boutonCompte.addActionListener(e -> basculerConnexion());

        menu.setLayout(new BoxLayout(menu, BoxLayout.Y_AXIS));
        menu.setBackground(Theme.BARRE);
        menu.setBorder(BorderFactory.createEmptyBorder(14, 10, 14, 10));
        menu.setPreferredSize(new Dimension(220, 0));

        add(haut, BorderLayout.NORTH);
        add(menu, BorderLayout.WEST);
        add(centre, BorderLayout.CENTER);
        construireMenu();
    }

    public void construireMenu() {
        menu.removeAll();
        centre.removeAll();
        ecrans.clear();
        boutonsMenu.clear();
        Utilisateur u = Session.utilisateur();
        Role role = u == null ? null : u.getRole();

        if (role == Role.VENDEUR) {
            ajouter("tableau", "Tableau de bord", EcranTableauVendeur::new);
        } else if (role == Role.ADMIN) {
            ajouter("tableau", "Tableau de bord", EcranTableauAdmin::new);
        }
        ajouter("recherche", "Rechercher", EcranRecherche::new);
        if (role == Role.CLIENT) {
            ajouter("panier", "Mon panier", EcranPanier::new);
            ajouter("commandes", "Mes commandes", EcranCommandes::new);
            ajouter("adresses", "Mes adresses", EcranAdresses::new);
            ajouter("boutique", "Ouvrir ma boutique", EcranBoutique::new);
        } else if (role == Role.VENDEUR) {
            ajouter("boutique", "Ma boutique", EcranBoutique::new);
            ajouter("offres", "Mes offres", EcranOffres::new);
            ajouter("stocks", "Stocks", EcranStocks::new);
            ajouter("souscommandes", "Sous-commandes", EcranSousCommandes::new);
            ajouter("releve", "Relevé et commissions", EcranReleve::new);
        } else if (role == Role.ADMIN) {
            ajouter("boutiques", "Boutiques", EcranAdminBoutiques::new);
            ajouter("categories", "Catégories", EcranCategories::new);
        }
        menu.add(Box.createVerticalGlue());

        if (u == null) {
            utilisateur.setText("Visiteur");
            boutonCompte.setText("Se connecter");
        } else {
            utilisateur.setText(u.getNom() + " (" + u.getRole().name().toLowerCase() + ")");
            boutonCompte.setText("Se déconnecter");
        }
        menu.revalidate();
        menu.repaint();
        afficher(ecrans.keySet().iterator().next());
    }

    private void ajouter(String cle, String libelle, Function<FenetrePrincipale, Ecran> fabrique) {
        Ecran ecran = fabrique.apply(this);
        ecrans.put(cle, ecran);
        centre.add(ecran, cle);
        JButton b = new JButton(libelle);
        b.setHorizontalAlignment(SwingConstants.LEFT);
        b.setAlignmentX(Component.LEFT_ALIGNMENT);
        b.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        b.setFocusPainted(false);
        b.setBorder(BorderFactory.createEmptyBorder(8, 12, 8, 12));
        b.setFont(Theme.POLICE_GRAS);
        b.addActionListener(e -> afficher(cle));
        boutonsMenu.put(cle, b);
        menu.add(b);
        menu.add(Box.createVerticalStrut(4));
    }

    public void afficher(String cle) {
        Ecran ecran = ecrans.get(cle);
        if (ecran == null) {
            return;
        }
        for (Map.Entry<String, JButton> e : boutonsMenu.entrySet()) {
            boolean actif = e.getKey().equals(cle);
            e.getValue().setBackground(actif ? Theme.PRIMAIRE : Theme.BARRE);
            e.getValue().setForeground(Color.WHITE);
            e.getValue().setOpaque(true);
        }
        cartes.show(centre, cle);
        ecran.rafraichir();
    }

    private void basculerConnexion() {
        if (Session.estConnecte()) {
            compteService.deconnecter();
            construireMenu();
        } else {
            DialogueConnexion d = new DialogueConnexion(this);
            d.setVisible(true);
            if (Session.estConnecte()) {
                construireMenu();
            }
        }
    }

    public boolean exigerConnexion() {
        if (!Session.estConnecte()) {
            DialogueConnexion d = new DialogueConnexion(this);
            d.setVisible(true);
            if (Session.estConnecte()) {
                construireMenu();
            }
        }
        return Session.estConnecte();
    }
}
