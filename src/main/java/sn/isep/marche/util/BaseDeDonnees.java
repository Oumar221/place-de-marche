package sn.isep.marche.util;

import java.sql.Connection;
import java.sql.SQLException;

public class BaseDeDonnees {

    private static ConnexionPool pool;
    private static volatile Boolean poolActif;

    private BaseDeDonnees() {
    }

    public static synchronized ConnexionPool pool() {
        if (pool == null) {
            pool = new ConnexionPool(
                    Config.get("db.url"),
                    Config.get("db.utilisateur"),
                    Config.get("db.motdepasse") == null ? "" : Config.get("db.motdepasse"),
                    Config.getInt("pool.taille", 10));
        }
        return pool;
    }

    public static boolean poolActif() {
        if (poolActif == null) {
            poolActif = !"false".equalsIgnoreCase(Config.get("pool.actif"));
        }
        return poolActif;
    }

    public static void activerPool(boolean actif) {
        poolActif = actif;
    }

    public static Connection connexion() {
        if (poolActif()) {
            return pool().prendre();
        }
        try {
            return pool().ouvrir();
        } catch (SQLException e) {
            throw new IllegalStateException("Connexion à MySQL impossible : " + e.getMessage(), e);
        }
    }

    public static void liberer(Connection c) {
        if (c == null) {
            return;
        }
        if (poolActif()) {
            pool().rendre(c);
        } else {
            try {
                c.close();
            } catch (SQLException ignoree) {
            }
        }
    }

    public static synchronized void fermer() {
        if (pool != null) {
            pool.fermer();
            pool = null;
        }
    }
}
