package sn.isep.marche.service;

import java.util.List;
import sn.isep.marche.modele.Categorie;
import sn.isep.marche.modele.PageRecherche;
import sn.isep.marche.modele.Produit;
import sn.isep.marche.util.Cache;
import sn.isep.marche.util.Config;

public class Caches {

    private static final int DUREE = Config.getInt("cache.duree.secondes", 60);

    public static final Cache<String, List<Categorie>> CATEGORIES = new Cache<>("Catégories", 600, 1);
    public static final Cache<Long, Produit> FICHES = new Cache<>("Fiches produit", DUREE, 5000);
    public static final Cache<String, PageRecherche> FACETTES = new Cache<>("Recherches et facettes", DUREE, 2000);

    private Caches() {
    }

    public static void categoriesModifiees() {
        CATEGORIES.vider();
        FACETTES.vider();
    }

    public static void offreModifiee(long produitId) {
        FICHES.invalider(produitId);
        FACETTES.vider();
    }

    public static void toutVider() {
        CATEGORIES.vider();
        FICHES.vider();
        FACETTES.vider();
    }
}
