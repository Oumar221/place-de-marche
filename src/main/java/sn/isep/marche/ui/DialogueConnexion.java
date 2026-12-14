package sn.isep.marche.ui;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTabbedPane;
import javax.swing.JTextField;
import sn.isep.marche.service.CompteService;

public class DialogueConnexion extends JDialog {

    private final CompteService compteService = new CompteService();

    public DialogueConnexion(JFrame parent) {
        super(parent, "Connexion", true);
        JTabbedPane onglets = new JTabbedPane();
        onglets.addTab("Se connecter", ongletConnexion());
        onglets.addTab("Créer un compte", ongletInscription(onglets));
        add(onglets);
        setSize(460, 400);
        setLocationRelativeTo(parent);
    }

    private JPanel ongletConnexion() {
        JTextField email = new JTextField(22);
        JPasswordField mdp = new JPasswordField(22);
        Formulaire f = new Formulaire()
                .ajouter("email", "E-mail", email)
                .ajouter("motDePasse", "Mot de passe", mdp);
        JButton valider = Theme.bouton("Se connecter");
        valider.addActionListener(e -> Tache.lancer(this, f,
                () -> compteService.connecter(email.getText(), new String(mdp.getPassword())),
                u -> dispose()));
        getRootPane().setDefaultButton(valider);
        return envelopper(f, valider);
    }

    private JPanel ongletInscription(JTabbedPane onglets) {
        JTextField nom = new JTextField(22);
        JTextField email = new JTextField(22);
        JPasswordField mdp = new JPasswordField(22);
        JTextField tel = new JTextField(22);
        Formulaire f = new Formulaire()
                .ajouter("nom", "Nom complet", nom)
                .ajouter("email", "E-mail", email)
                .ajouter("motDePasse", "Mot de passe", mdp)
                .ajouter("telephone", "Téléphone", tel);
        JButton valider = Theme.bouton("Créer mon compte");
        valider.addActionListener(e -> Tache.lancer(this, f,
                () -> compteService.inscrire(nom.getText(), email.getText(), new String(mdp.getPassword()), tel.getText()),
                u -> {
                    Messages.info(this, "Compte créé. Vous pouvez vous connecter.");
                    onglets.setSelectedIndex(0);
                }));
        return envelopper(f, valider);
    }

    private JPanel envelopper(Formulaire f, JButton bouton) {
        JPanel p = new JPanel(new BorderLayout());
        p.setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));
        p.add(f.panneau(), BorderLayout.NORTH);
        JPanel bas = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        bas.add(bouton);
        p.add(bas, BorderLayout.SOUTH);
        return p;
    }
}
