package sn.isep.marche.util;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.TimeUnit;

public class ConnexionPool {

    private final String url;
    private final String utilisateur;
    private final String motDePasse;
    private final BlockingQueue<Connection> disponibles;
    private final List<Connection> toutes = new ArrayList<>();

    public ConnexionPool(String url, String utilisateur, String motDePasse, int taille) {
        this.url = url;
        this.utilisateur = utilisateur;
        this.motDePasse = motDePasse;
        this.disponibles = new ArrayBlockingQueue<>(taille);
        try {
            for (int i = 0; i < taille; i++) {
                Connection c = ouvrir();
                toutes.add(c);
                disponibles.add(c);
            }
        } catch (SQLException e) {
            fermer();
            throw new IllegalStateException("Connexion à MySQL impossible : " + e.getMessage(), e);
        }
    }

    public Connection ouvrir() throws SQLException {
        return DriverManager.getConnection(url, utilisateur, motDePasse);
    }

    public Connection prendre() {
        try {
            Connection c = disponibles.poll(10, TimeUnit.SECONDS);
            if (c == null) {
                throw new IllegalStateException("Aucune connexion disponible dans le pool");
            }
            if (!c.isValid(2)) {
                toutes.remove(c);
                c = ouvrir();
                toutes.add(c);
            }
            return c;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Attente de connexion interrompue", e);
        } catch (SQLException e) {
            throw new IllegalStateException("Connexion à MySQL impossible : " + e.getMessage(), e);
        }
    }

    public void rendre(Connection c) {
        if (c != null) {
            disponibles.offer(c);
        }
    }

    public int getTaille() {
        return toutes.size();
    }

    public void fermer() {
        for (Connection c : toutes) {
            try {
                c.close();
            } catch (SQLException ignoree) {
            }
        }
        toutes.clear();
        disponibles.clear();
    }
}
