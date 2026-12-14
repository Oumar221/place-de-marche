package sn.isep.marche.ui;

import java.awt.Component;
import javax.swing.JOptionPane;
import sn.isep.marche.modele.MetierException;

public class Messages {

    private Messages() {
    }

    public static void info(Component parent, String message) {
        JOptionPane.showMessageDialog(parent, message, "Information", JOptionPane.INFORMATION_MESSAGE);
    }

    public static void erreur(Component parent, Throwable e) {
        String message;
        if (e instanceof MetierException) {
            message = e.getMessage();
        } else {
            message = "Une erreur est survenue : " + e.getMessage();
            e.printStackTrace();
        }
        JOptionPane.showMessageDialog(parent, message, "Erreur", JOptionPane.ERROR_MESSAGE);
    }

    public static boolean confirmer(Component parent, String question) {
        return JOptionPane.showConfirmDialog(parent, question, "Confirmation",
                JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE) == JOptionPane.YES_OPTION;
    }
}
