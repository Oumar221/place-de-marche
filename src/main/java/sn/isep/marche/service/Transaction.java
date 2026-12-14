package sn.isep.marche.service;

import java.sql.Connection;
import java.sql.SQLException;
import sn.isep.marche.util.BaseDeDonnees;
import sn.isep.marche.util.ConnexionPool;

public class Transaction {

    public interface Travail<T> {
        T executer(Connection c) throws SQLException;
    }

    private Transaction() {
    }

    public static <T> T executer(Travail<T> travail) {
        ConnexionPool pool = BaseDeDonnees.pool();
        Connection c = pool.prendre();
        try {
            c.setAutoCommit(false);
            T resultat = travail.executer(c);
            c.commit();
            return resultat;
        } catch (SQLException e) {
            annuler(c);
            throw new ErreurBaseException(e);
        } catch (RuntimeException e) {
            annuler(c);
            throw e;
        } finally {
            remettre(c);
            pool.rendre(c);
        }
    }

    public static <T> T lire(Travail<T> travail) {
        ConnexionPool pool = BaseDeDonnees.pool();
        Connection c = pool.prendre();
        try {
            return travail.executer(c);
        } catch (SQLException e) {
            throw new ErreurBaseException(e);
        } finally {
            pool.rendre(c);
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
