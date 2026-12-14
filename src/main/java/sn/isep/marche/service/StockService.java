package sn.isep.marche.service;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import sn.isep.marche.dao.BoutiqueDao;
import sn.isep.marche.dao.BoutiqueDaoJdbc;
import sn.isep.marche.dao.MouvementStockDao;
import sn.isep.marche.dao.MouvementStockDaoJdbc;
import sn.isep.marche.dao.OffreDao;
import sn.isep.marche.dao.OffreDaoJdbc;
import sn.isep.marche.modele.Boutique;
import sn.isep.marche.modele.DonneeInvalideException;
import sn.isep.marche.modele.ElementIntrouvableException;
import sn.isep.marche.modele.MouvementStock;
import sn.isep.marche.modele.Offre;
import sn.isep.marche.modele.Role;
import sn.isep.marche.modele.TypeMouvement;
import sn.isep.marche.modele.Utilisateur;
import sn.isep.marche.util.Journal;

public class StockService {

    private final OffreDao offreDao = new OffreDaoJdbc();
    private final BoutiqueDao boutiqueDao = new BoutiqueDaoJdbc();
    private final MouvementStockDao mouvementDao = new MouvementStockDaoJdbc();

    public Offre ajuster(long offreId, TypeMouvement type, int quantite, String commentaire) {
        Utilisateur u = Session.exiger(Role.VENDEUR);
        if (type != TypeMouvement.ENTREE && type != TypeMouvement.SORTIE && type != TypeMouvement.AJUSTEMENT) {
            throw new DonneeInvalideException("type", "Type de mouvement non autorisé");
        }
        if (quantite < 0 || (quantite == 0 && type != TypeMouvement.AJUSTEMENT)) {
            throw new DonneeInvalideException("quantite", "La quantité doit être positive");
        }
        return Transaction.executer(c -> {
            Offre o = offreDao.trouverPourModification(c, offreId);
            verifierProprietaire(c, u, o);
            int nouveau;
            if (type == TypeMouvement.ENTREE) {
                nouveau = o.getStockPhysique() + quantite;
            } else if (type == TypeMouvement.SORTIE) {
                nouveau = o.getStockPhysique() - quantite;
            } else {
                nouveau = quantite;
            }
            if (nouveau < o.getStockReserve()) {
                throw new DonneeInvalideException("quantite", "Le stock ne peut pas descendre sous le stock réservé (" + o.getStockReserve() + ")");
            }
            int ecart = nouveau - o.getStockPhysique();
            o.setStockPhysique(nouveau);
            offreDao.modifierStock(c, o);
            mouvementDao.ajouter(c, new MouvementStock(o.getId(), type, type == TypeMouvement.AJUSTEMENT ? ecart : quantite, commentaire));
            verifierSeuil(o);
            Caches.offreModifiee(o.getProduitId());
            return o;
        });
    }

    public List<MouvementStock> historique(long offreId) {
        Utilisateur u = Session.exiger(Role.VENDEUR);
        return Transaction.lire(c -> {
            verifierProprietaire(c, u, offreDao.trouverParId(c, offreId));
            return mouvementDao.listerParOffre(c, offreId);
        });
    }

    public List<Offre> offresSousSeuil() {
        Utilisateur u = Session.exiger(Role.VENDEUR);
        return Transaction.lire(c -> {
            Boutique b = boutiqueDao.trouverParVendeur(c, u.getId());
            return b == null ? new ArrayList<>() : offreDao.listerSousSeuil(c, b.getId());
        });
    }

    static void verifierSeuil(Offre o) {
        if (o.sousSeuil()) {
            Journal.alerte("Stock bas : " + o.getProduitNom() + " (" + o.getBoutiqueNom() + ") disponible = "
                    + o.getStockDisponible() + ", seuil = " + o.getSeuilAlerte());
        }
    }

    private void verifierProprietaire(Connection c, Utilisateur u, Offre o) throws SQLException {
        Boutique b = boutiqueDao.trouverParVendeur(c, u.getId());
        if (o == null || b == null || !o.getBoutiqueId().equals(b.getId())) {
            throw new ElementIntrouvableException("Offre introuvable dans votre boutique");
        }
    }
}
