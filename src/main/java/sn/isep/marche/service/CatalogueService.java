package sn.isep.marche.service;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import sn.isep.marche.dao.BoutiqueDao;
import sn.isep.marche.dao.BoutiqueDaoJdbc;
import sn.isep.marche.dao.CategorieDao;
import sn.isep.marche.dao.CategorieDaoJdbc;
import sn.isep.marche.dao.MouvementStockDao;
import sn.isep.marche.dao.MouvementStockDaoJdbc;
import sn.isep.marche.dao.OffreDao;
import sn.isep.marche.dao.OffreDaoJdbc;
import sn.isep.marche.dao.ProduitDao;
import sn.isep.marche.dao.ProduitDaoJdbc;
import sn.isep.marche.modele.AttributProduit;
import sn.isep.marche.modele.Boutique;
import sn.isep.marche.modele.Categorie;
import sn.isep.marche.modele.DonneeInvalideException;
import sn.isep.marche.modele.ElementIntrouvableException;
import sn.isep.marche.modele.EtatOffre;
import sn.isep.marche.modele.MouvementStock;
import sn.isep.marche.modele.Offre;
import sn.isep.marche.modele.Produit;
import sn.isep.marche.modele.Role;
import sn.isep.marche.modele.TypeMouvement;
import sn.isep.marche.modele.Utilisateur;

public class CatalogueService {

    public static final int TAILLE_PAGE = 50;

    private final CategorieDao categorieDao = new CategorieDaoJdbc();
    private final ProduitDao produitDao = new ProduitDaoJdbc();
    private final OffreDao offreDao = new OffreDaoJdbc();
    private final BoutiqueDao boutiqueDao = new BoutiqueDaoJdbc();
    private final MouvementStockDao mouvementDao = new MouvementStockDaoJdbc();

    public Categorie creerCategorie(String nom, Long parentId, BigDecimal taux) {
        Session.exiger(Role.ADMIN);
        if (nom == null || nom.isBlank()) {
            throw new DonneeInvalideException("nom", "Le nom de la catégorie est obligatoire");
        }
        CommissionService.verifierTaux(taux);
        return Transaction.executer(c -> {
            if (parentId != null && categorieDao.trouverParId(c, parentId) == null) {
                throw new ElementIntrouvableException("Catégorie parente introuvable");
            }
            Categorie cat = new Categorie();
            cat.setNom(nom.trim());
            cat.setParentId(parentId);
            cat.setTauxCommission(taux);
            categorieDao.ajouter(c, cat);
            Caches.categoriesModifiees();
            return cat;
        });
    }

    public void modifierTauxCategorie(long categorieId, BigDecimal taux) {
        Session.exiger(Role.ADMIN);
        CommissionService.verifierTaux(taux);
        Transaction.executer(c -> {
            categorieDao.modifierTaux(c, categorieId, taux);
            Caches.categoriesModifiees();
            return null;
        });
    }

    public List<Categorie> listerCategories() {
        return Transaction.lire(categorieDao::listerToutes);
    }

    public List<Categorie> arbreCategories() {
        return Caches.CATEGORIES.obtenir("arbre", this::construireArbre);
    }

    private List<Categorie> construireArbre() {
        List<Categorie> toutes = listerCategories();
        Map<Long, Categorie> parId = new HashMap<>();
        for (Categorie cat : toutes) {
            cat.getEnfants().clear();
            parId.put(cat.getId(), cat);
        }
        List<Categorie> racines = new ArrayList<>();
        for (Categorie cat : toutes) {
            Categorie parent = cat.getParentId() == null ? null : parId.get(cat.getParentId());
            if (parent == null) {
                racines.add(cat);
            } else {
                parent.getEnfants().add(cat);
            }
        }
        return racines;
    }

    public Produit creerProduit(String nom, String description, String marque, Long categorieId, Map<String, String> attributs) {
        Utilisateur u = Session.exiger(Role.VENDEUR, Role.ADMIN);
        if (nom == null || nom.isBlank()) {
            throw new DonneeInvalideException("nom", "Le nom du produit est obligatoire");
        }
        if (categorieId == null) {
            throw new DonneeInvalideException("categorie", "Choisissez une catégorie");
        }
        return Transaction.executer(c -> {
            if (u.getRole() == Role.VENDEUR) {
                boutiqueValidee(c, u);
            }
            if (categorieDao.trouverParId(c, categorieId) == null) {
                throw new ElementIntrouvableException("Catégorie introuvable");
            }
            Produit p = new Produit();
            p.setNom(nom.trim());
            p.setDescription(description);
            p.setMarque(marque == null || marque.isBlank() ? null : marque.trim());
            p.setCategorieId(categorieId);
            if (attributs != null) {
                for (Map.Entry<String, String> e : attributs.entrySet()) {
                    if (e.getKey() != null && !e.getKey().isBlank() && e.getValue() != null && !e.getValue().isBlank()) {
                        p.getAttributs().add(new AttributProduit(e.getKey().trim().toLowerCase(), e.getValue().trim().toLowerCase()));
                    }
                }
            }
            produitDao.ajouter(c, p);
            return p;
        });
    }

    public List<Produit> listerProduits(String texte, int page) {
        return Transaction.lire(c -> produitDao.lister(c, texte, Math.max(0, page), TAILLE_PAGE));
    }

    public int compterProduits(String texte) {
        return Transaction.lire(c -> produitDao.compter(c, texte));
    }

    public Produit ficheProduit(long produitId) {
        return Caches.FICHES.obtenir(produitId, () -> chargerFiche(produitId));
    }

    private Produit chargerFiche(long produitId) {
        return Transaction.lire(c -> {
            Produit p = produitDao.trouverParId(c, produitId);
            if (p == null) {
                throw new ElementIntrouvableException("Produit introuvable");
            }
            p.setOffres(offreDao.listerActivesParProduit(c, produitId));
            return p;
        });
    }

    public Offre publierOffre(long produitId, BigDecimal prix, int stock, int seuil, EtatOffre etat) {
        Utilisateur u = Session.exiger(Role.VENDEUR);
        if (prix == null || prix.signum() <= 0) {
            throw new DonneeInvalideException("prix", "Le prix doit être supérieur à 0");
        }
        if (stock < 0) {
            throw new DonneeInvalideException("stock", "Le stock ne peut pas être négatif");
        }
        if (seuil < 0) {
            throw new DonneeInvalideException("seuil", "Le seuil d'alerte ne peut pas être négatif");
        }
        EtatOffre etatOffre = etat == null ? EtatOffre.NEUF : etat;
        return Transaction.executer(c -> {
            Boutique b = boutiqueValidee(c, u);
            if (produitDao.trouverParId(c, produitId) == null) {
                throw new ElementIntrouvableException("Produit introuvable");
            }
            if (offreDao.existe(c, b.getId(), produitId, etatOffre)) {
                throw new DonneeInvalideException("Vous avez déjà une offre " + etatOffre.name().toLowerCase() + " pour ce produit");
            }
            Offre o = new Offre();
            o.setProduitId(produitId);
            o.setBoutiqueId(b.getId());
            o.setPrix(prix);
            o.setStockPhysique(stock);
            o.setSeuilAlerte(seuil);
            o.setEtat(etatOffre);
            o.setActive(true);
            offreDao.ajouter(c, o);
            if (stock > 0) {
                mouvementDao.ajouter(c, new MouvementStock(o.getId(), TypeMouvement.ENTREE, stock, "Stock initial"));
            }
            Caches.offreModifiee(produitId);
            return offreDao.trouverParId(c, o.getId());
        });
    }

    public List<Offre> mesOffres() {
        Utilisateur u = Session.exiger(Role.VENDEUR);
        return Transaction.lire(c -> {
            Boutique b = boutiqueDao.trouverParVendeur(c, u.getId());
            return b == null ? new ArrayList<>() : offreDao.listerParBoutique(c, b.getId());
        });
    }

    public void changerActivation(long offreId, boolean active) {
        Utilisateur u = Session.exiger(Role.VENDEUR);
        Transaction.executer(c -> {
            Offre o = offreDuVendeur(c, u, offreId);
            if (active) {
                boutiqueValidee(c, u);
            }
            offreDao.changerActivation(c, o.getId(), active);
            Caches.offreModifiee(o.getProduitId());
            return null;
        });
    }

    public void modifierPrix(long offreId, BigDecimal prix) {
        Utilisateur u = Session.exiger(Role.VENDEUR);
        if (prix == null || prix.signum() <= 0) {
            throw new DonneeInvalideException("prix", "Le prix doit être supérieur à 0");
        }
        Transaction.executer(c -> {
            Offre o = offreDuVendeur(c, u, offreId);
            offreDao.modifierPrix(c, offreId, prix);
            Caches.offreModifiee(o.getProduitId());
            return null;
        });
    }

    Boutique boutiqueValidee(Connection c, Utilisateur u) throws SQLException {
        Boutique b = boutiqueDao.trouverParVendeur(c, u.getId());
        if (b == null || !b.estValidee()) {
            throw new DonneeInvalideException("Votre boutique doit être validée pour publier des offres");
        }
        return b;
    }

    Offre offreDuVendeur(Connection c, Utilisateur u, long offreId) throws SQLException {
        Boutique b = boutiqueDao.trouverParVendeur(c, u.getId());
        Offre o = offreDao.trouverParId(c, offreId);
        if (o == null || b == null || !o.getBoutiqueId().equals(b.getId())) {
            throw new ElementIntrouvableException("Offre introuvable dans votre boutique");
        }
        return o;
    }
}
