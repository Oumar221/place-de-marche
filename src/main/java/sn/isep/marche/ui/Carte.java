package sn.isep.marche.ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Font;
import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;

public class Carte extends JPanel {

    private final JLabel valeur = new JLabel("…");

    public Carte(String titre, Color couleur) {
        super(new BorderLayout(0, 6));
        setBackground(Color.WHITE);
        setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 5, 0, 0, couleur),
                BorderFactory.createEmptyBorder(14, 16, 14, 16)));
        JLabel t = new JLabel(titre);
        t.setForeground(Color.GRAY);
        valeur.setFont(new Font("SansSerif", Font.BOLD, 26));
        valeur.setForeground(Theme.TEXTE);
        add(t, BorderLayout.NORTH);
        add(valeur, BorderLayout.CENTER);
    }

    public void valeur(String texte) {
        valeur.setText(texte);
    }
}
