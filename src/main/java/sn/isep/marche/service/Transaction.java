package sn.isep.marche.service;

import java.sql.Connection;
import java.sql.SQLException;
import sn.isep.marche.util.BaseDeDonnees;

public class Transaction {

    private static final int ESSAIS_MAX = 3;

    public interface Travail<T> {
        T executer(Connection c) throws SQLException;
    }

    private Transaction() {
    }

    public static <T> T executer(Travail<T> travail) {
        for (int essai = 1; ; essai++) {
            Connection c = BaseDeDonnees.connexion();
            try {
                c.setAutoCommit(false);
                T resultat = travail.executer(c);
                c.commit();
                return resultat;
            } catch (SQLException e) {
                annuler(c);
                if (!interblocage(e) || essai == ESSAIS_MAX) {
                    throw new ErreurBaseException(e);
                }
            } catch (RuntimeException e) {
                annuler(c);
                throw e;
            } finally {
                remettre(c);
                BaseDeDonnees.liberer(c);
            }
            attendre(essai);
        }
    }

    public static <T> T lire(Travail<T> travail) {
        Connection c = BaseDeDonnees.connexion();
        try {
            return travail.executer(c);
        } catch (SQLException e) {
            throw new ErreurBaseException(e);
        } finally {
            BaseDeDonnees.liberer(c);
        }
    }

    private static boolean interblocage(SQLException e) {
        return "40001".equals(e.getSQLState()) || e.getErrorCode() == 1213 || e.getErrorCode() == 1205;
    }

    private static void attendre(int essai) {
        try {
            Thread.sleep(20L * essai + (long) (Math.random() * 30));
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private static void annuler(Connection c) {
        try {
            c.rollback();
        } catch (SQLException ignoree) {
        }
    }

    private static void remettre(Connection c) {
        try {
            c.setAutoCommit(true);
        } catch (SQLException ignoree) {
        }
    }
}
