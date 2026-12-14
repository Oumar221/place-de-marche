package sn.isep.marche.service;

import java.util.Arrays;
import sn.isep.marche.modele.AccesRefuseException;
import sn.isep.marche.modele.Role;
import sn.isep.marche.modele.Utilisateur;

public class Session {

    private static volatile Utilisateur courant;
    private static final ThreadLocal<Utilisateur> PAR_THREAD = new ThreadLocal<>();

    private Session() {
    }

    public static void ouvrir(Utilisateur u) {
        courant = u;
    }

    public static void ouvrirPourThread(Utilisateur u) {
        PAR_THREAD.set(u);
    }

    public static void fermer() {
        courant = null;
        PAR_THREAD.remove();
    }

    public static Utilisateur utilisateur() {
        Utilisateur u = PAR_THREAD.get();
        return u != null ? u : courant;
    }

    public static boolean estConnecte() {
        return utilisateur() != null;
    }

    public static Utilisateur exiger(Role... roles) {
        Utilisateur u = utilisateur();
        if (u == null) {
            throw new AccesRefuseException("Vous devez être connecté");
        }
        if (roles.length > 0 && !Arrays.asList(roles).contains(u.getRole())) {
            throw new AccesRefuseException("Action non autorisée pour votre rôle");
        }
        return u;
    }
}
