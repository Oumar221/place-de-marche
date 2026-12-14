package sn.isep.marche.util;

public class BaseDeDonnees {

    private static ConnexionPool pool;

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

    public static synchronized void fermer() {
        if (pool != null) {
            pool.fermer();
            pool = null;
        }
    }
}
