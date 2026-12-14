package sn.isep.marche.util;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Supplier;

public class Cache<K, V> {

    private static volatile Boolean actif;

    private record Entree<V>(V valeur, long expiration) {
    }

    private final String nom;
    private final long dureeNanos;
    private final int tailleMax;
    private final Map<K, Entree<V>> entrees = new ConcurrentHashMap<>();
    private final Map<K, Object> verrous = new ConcurrentHashMap<>();
    private final AtomicLong succes = new AtomicLong();
    private final AtomicLong echecs = new AtomicLong();

    public Cache(String nom, int dureeSecondes, int tailleMax) {
        this.nom = nom;
        this.dureeNanos = dureeSecondes * 1_000_000_000L;
        this.tailleMax = tailleMax;
    }

    public V obtenir(K cle, Supplier<V> chargeur) {
        if (!estActif()) {
            return chargeur.get();
        }
        long maintenant = System.nanoTime();
        Entree<V> e = entrees.get(cle);
        if (e != null && e.expiration() > maintenant) {
            succes.incrementAndGet();
            return e.valeur();
        }
        Object verrou = verrous.computeIfAbsent(cle, k -> new Object());
        try {
            synchronized (verrou) {
                e = entrees.get(cle);
                if (e != null && e.expiration() > System.nanoTime()) {
                    succes.incrementAndGet();
                    return e.valeur();
                }
                echecs.incrementAndGet();
                V valeur = chargeur.get();
                if (entrees.size() >= tailleMax) {
                    nettoyer(System.nanoTime());
                }
                if (entrees.size() < tailleMax) {
                    entrees.put(cle, new Entree<>(valeur, System.nanoTime() + dureeNanos));
                }
                return valeur;
            }
        } finally {
            verrous.remove(cle, verrou);
        }
    }

    public void invalider(K cle) {
        entrees.remove(cle);
    }

    public void vider() {
        entrees.clear();
    }

    private void nettoyer(long maintenant) {
        entrees.entrySet().removeIf(en -> en.getValue().expiration() <= maintenant);
        if (entrees.size() >= tailleMax) {
            entrees.clear();
        }
    }

    public String statistiques() {
        long s = succes.get();
        long total = s + echecs.get();
        return nom + " : " + entrees.size() + " entrée(s), " + s + "/" + total + " succès"
                + (total == 0 ? "" : String.format(" (%.0f %%)", 100.0 * s / total));
    }

    public static boolean estActif() {
        if (actif == null) {
            actif = !"false".equalsIgnoreCase(Config.get("cache.actif"));
        }
        return actif;
    }

    public static void activer(boolean valeur) {
        actif = valeur;
    }
}
