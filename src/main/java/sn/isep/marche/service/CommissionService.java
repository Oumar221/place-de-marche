package sn.isep.marche.service;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import sn.isep.marche.dao.BoutiqueDao;
import sn.isep.marche.dao.BoutiqueDaoJdbc;
import sn.isep.marche.dao.CategorieDao;
import sn.isep.marche.dao.CategorieDaoJdbc;
import sn.isep.marche.dao.ParametreDao;
import sn.isep.marche.dao.ParametreDaoJdbc;
import sn.isep.marche.dao.ProduitDao;
import sn.isep.marche.dao.ProduitDaoJdbc;
import sn.isep.marche.modele.Boutique;
import sn.isep.marche.modele.Categorie;
import sn.isep.marche.modele.DonneeInvalideException;
import sn.isep.marche.modele.Produit;
import sn.isep.marche.modele.Role;

public class CommissionService {

    public static final BigDecimal TAUX_DEFAUT = new BigDecimal("0.10");

    private final BoutiqueDao boutiqueDao = new BoutiqueDaoJdbc();
    private final CategorieDao categorieDao = new CategorieDaoJdbc();
    private final ProduitDao produitDao = new ProduitDaoJdbc();
    private final ParametreDao parametreDao = new ParametreDaoJdbc();

    public BigDecimal tauxApplicable(Connection c, long boutiqueId, long produitId) throws SQLException {
        Boutique b = boutiqueDao.trouverParId(c, boutiqueId);
        if (b != null && b.getTauxCommission() != null) {
            return b.getTauxCommission();
        }
        Produit p = produitDao.trouverParId(c, produitId);
        Long categorieId = p == null ? null : p.getCategorieId();
        while (categorieId != null) {
            Categorie cat = categorieDao.trouverParId(c, categorieId);
            if (cat == null) {
                break;
            }
            if (cat.getTauxCommission() != null) {
                return cat.getTauxCommission();
            }
            categorieId = cat.getParentId();
        }
        return tauxDefaut(c);
    }

    public BigDecimal tauxDefaut(Connection c) throws SQLException {
        String valeur = parametreDao.lire(c, "commission.defaut");
        return valeur == null ? TAUX_DEFAUT : new BigDecimal(valeur);
    }

    public BigDecimal lireTauxDefaut() {
        return Transaction.lire(this::tauxDefaut);
    }

    public void modifierTauxDefaut(BigDecimal taux) {
        Session.exiger(Role.ADMIN);
        verifierTaux(taux);
        Transaction.executer(c -> {
            parametreDao.ecrire(c, "commission.defaut", taux.toPlainString());
            return null;
        });
    }

    public static void verifierTaux(BigDecimal taux) {
        if (taux != null && (taux.signum() < 0 || taux.compareTo(BigDecimal.ONE) > 0)) {
            throw new DonneeInvalideException("taux", "Le taux doit être compris entre 0 et 100 %");
        }
    }
}
