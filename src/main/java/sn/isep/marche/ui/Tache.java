package sn.isep.marche.ui;

import java.awt.Component;
import java.awt.Cursor;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;
import java.util.function.Supplier;
import javax.swing.SwingWorker;
import sn.isep.marche.modele.DonneeInvalideException;

public class Tache {

    private Tache() {
    }

    public static <T> void lancer(Component parent, Supplier<T> travail, Consumer<T> suite) {
        lancer(parent, null, travail, suite);
    }

    public static <T> void lancer(Component parent, Formulaire formulaire, Supplier<T> travail, Consumer<T> suite) {
        if (parent != null) {
            parent.setCursor(Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR));
        }
        if (formulaire != null) {
            formulaire.effacerErreurs();
        }
        new SwingWorker<T, Void>() {
            @Override
            protected T doInBackground() {
                return travail.get();
            }

            @Override
            protected void done() {
                if (parent != null) {
                    parent.setCursor(Cursor.getDefaultCursor());
                }
                try {
                    T resultat = get();
                    if (suite != null) {
                        suite.accept(resultat);
                    }
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException e) {
                    Throwable cause = e.getCause();
                    if (formulaire != null && cause instanceof DonneeInvalideException die && formulaire.afficherErreur(die)) {
                        return;
                    }
                    Messages.erreur(parent, cause);
                }
            }
        }.execute();
    }

    public static void executer(Component parent, Runnable travail, Runnable suite) {
        lancer(parent, () -> {
            travail.run();
            return null;
        }, r -> {
            if (suite != null) {
                suite.run();
            }
        });
    }
}
