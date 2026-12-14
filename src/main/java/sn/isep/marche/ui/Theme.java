package sn.isep.marche.ui;

import java.awt.Color;
import java.awt.Cursor;
import java.awt.Font;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.UIManager;

public class Theme {

    public static final Color PRIMAIRE = new Color(0x1F6F5C);
    public static final Color PRIMAIRE_CLAIR = new Color(0xE3F1EC);
    public static final Color ACCENT = new Color(0xE8A33D);
    public static final Color FOND = new Color(0xF6F7F9);
    public static final Color BARRE = new Color(0x183B33);
    public static final Color TEXTE = new Color(0x22272E);
    public static final Color ERREUR = new Color(0xC62828);
    public static final Color SUCCES = new Color(0x2E7D32);

    public static final Font POLICE = new Font("SansSerif", Font.PLAIN, 13);
    public static final Font POLICE_GRAS = new Font("SansSerif", Font.BOLD, 13);
    public static final Font TITRE = new Font("SansSerif", Font.BOLD, 20);
    public static final Font PETITE = new Font("SansSerif", Font.PLAIN, 11);

    private Theme() {
    }

    public static void appliquer() {
        try {
            UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName());
        } catch (Exception ignoree) {
        }
        UIManager.put("Label.font", POLICE);
        UIManager.put("Button.font", POLICE_GRAS);
        UIManager.put("TextField.font", POLICE);
        UIManager.put("PasswordField.font", POLICE);
        UIManager.put("ComboBox.font", POLICE);
        UIManager.put("Table.font", POLICE);
        UIManager.put("TableHeader.font", POLICE_GRAS);
        UIManager.put("TextArea.font", POLICE);
        UIManager.put("Panel.background", FOND);
        UIManager.put("OptionPane.background", FOND);
        UIManager.put("Table.selectionBackground", PRIMAIRE_CLAIR);
        UIManager.put("Table.selectionForeground", TEXTE);
    }

    public static JButton bouton(String texte) {
        JButton b = new JButton(texte);
        b.setBackground(PRIMAIRE);
        b.setForeground(Color.WHITE);
        b.setFocusPainted(false);
        b.setBorder(BorderFactory.createEmptyBorder(7, 14, 7, 14));
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return b;
    }

    public static JButton boutonSecondaire(String texte) {
        JButton b = bouton(texte);
        b.setBackground(Color.WHITE);
        b.setForeground(PRIMAIRE);
        b.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(PRIMAIRE),
                BorderFactory.createEmptyBorder(6, 13, 6, 13)));
        return b;
    }

    public static JButton boutonDanger(String texte) {
        JButton b = bouton(texte);
        b.setBackground(ERREUR);
        return b;
    }

    public static JLabel titre(String texte) {
        JLabel l = new JLabel(texte);
        l.setFont(TITRE);
        l.setForeground(TEXTE);
        l.setBorder(BorderFactory.createEmptyBorder(0, 0, 12, 0));
        return l;
    }
}
