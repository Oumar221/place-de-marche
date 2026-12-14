package sn.isep.marche.ui;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JPanel;

public abstract class Ecran extends JPanel {

    protected final FenetrePrincipale fenetre;

    protected Ecran(FenetrePrincipale fenetre, String titre) {
        super(new BorderLayout(10, 10));
        this.fenetre = fenetre;
        setBorder(BorderFactory.createEmptyBorder(20, 24, 20, 24));
        add(Theme.titre(titre), BorderLayout.NORTH);
    }

    public abstract void rafraichir();

    protected JPanel barreBoutons(JButton... boutons) {
        JPanel p = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        p.setOpaque(false);
        for (JButton b : boutons) {
            p.add(b);
        }
        return p;
    }
}
