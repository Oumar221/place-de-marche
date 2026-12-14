package sn.isep.marche.ui;

import java.time.LocalDateTime;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import sn.isep.marche.service.CommandeService;
import sn.isep.marche.util.BaseDeDonnees;

public class Application {

    public static void main(String[] args) {
        Theme.appliquer();
        try {
            BaseDeDonnees.pool();
        } catch (IllegalStateException e) {
            JOptionPane.showMessageDialog(null, e.getMessage() + "\nVérifiez config.properties et que MySQL est démarré.",
                    "Base de données", JOptionPane.ERROR_MESSAGE);
            System.exit(1);
        }
        demarrerExpiration();
        SwingUtilities.invokeLater(() -> new FenetrePrincipale().setVisible(true));
    }

    private static void demarrerExpiration() {
        CommandeService commandeService = new CommandeService();
        ScheduledExecutorService planificateur = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "expiration-commandes");
            t.setDaemon(true);
            return t;
        });
        planificateur.scheduleAtFixedRate(() -> {
            try {
                commandeService.expirerCommandes(LocalDateTime.now());
            } catch (RuntimeException e) {
                System.err.println("Expiration des commandes : " + e.getMessage());
            }
        }, 1, 1, TimeUnit.MINUTES);
    }
}
