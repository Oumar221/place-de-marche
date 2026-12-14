package sn.isep.marche.ui;

import java.awt.BorderLayout;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JPanel;
import javax.swing.JTextField;
import sn.isep.marche.modele.Adresse;
import sn.isep.marche.service.CompteService;

public class EcranAdresses extends Ecran {

    private final CompteService compteService = new CompteService();
    private final Tableau<Adresse> tableau = new Tableau<>(
            new String[]{"Libellé", "Rue", "Ville", "Pays", "Par défaut"},
            Adresse::getLibelle, Adresse::getRue, Adresse::getVille, Adresse::getPays, a -> a.isParDefaut() ? "Oui" : "");

    public EcranAdresses(FenetrePrincipale fenetre) {
        super(fenetre, "Mes adresses de livraison");
        JTextField libelle = new JTextField(18);
        JTextField rue = new JTextField(18);
        JTextField ville = new JTextField(18);
        JTextField pays = new JTextField("Sénégal", 18);
        JTextField tel = new JTextField(18);
        JCheckBox defaut = new JCheckBox("Adresse par défaut");
        defaut.setOpaque(false);
        Formulaire f = new Formulaire()
                .ajouter("libelle", "Libellé", libelle)
                .ajouter("rue", "Rue", rue)
                .ajouter("ville", "Ville", ville)
                .ajouter("pays", "Pays", pays)
                .ajouter("telephone", "Téléphone", tel)
                .ajouter("defaut", "", defaut);
        JButton ajouter = Theme.bouton("Ajouter l'adresse");
        JButton parDefaut = Theme.boutonSecondaire("Définir par défaut");

        JPanel droite = new JPanel(new BorderLayout());
        droite.setBorder(BorderFactory.createTitledBorder("Nouvelle adresse"));
        droite.add(f.panneau(), BorderLayout.NORTH);
        droite.add(barreBoutons(ajouter), BorderLayout.SOUTH);

        JPanel gauche = new JPanel(new BorderLayout(0, 8));
        gauche.setOpaque(false);
        gauche.add(tableau.defilement(), BorderLayout.CENTER);
        gauche.add(barreBoutons(parDefaut), BorderLayout.SOUTH);

        add(gauche, BorderLayout.CENTER);
        add(droite, BorderLayout.EAST);

        ajouter.addActionListener(e -> Tache.lancer(this, f,
                () -> compteService.ajouterAdresse(libelle.getText(), rue.getText(), ville.getText(), pays.getText(), tel.getText(), defaut.isSelected()),
                a -> {
                    libelle.setText("");
                    rue.setText("");
                    ville.setText("");
                    tel.setText("");
                    defaut.setSelected(false);
                    rafraichir();
                }));
        parDefaut.addActionListener(e -> {
            Adresse a = tableau.selection();
            if (a != null) {
                Tache.executer(this, () -> compteService.definirAdresseParDefaut(a.getId()), this::rafraichir);
            }
        });
    }

    @Override
    public void rafraichir() {
        Tache.lancer(this, compteService::mesAdresses, tableau::remplir);
    }
}
