package sn.isep.marche.service;

import java.math.BigDecimal;
import java.util.List;
import sn.isep.marche.dao.OffreDao;
import sn.isep.marche.dao.OffreDaoJdbc;
import sn.isep.marche.dao.PanierDao;
import sn.isep.marche.dao.PanierDaoJdbc;
import sn.isep.marche.modele.DonneeInvalideException;
import sn.isep.marche.modele.ElementIntrouvableException;
import sn.isep.marche.modele.LignePanier;
import sn.isep.marche.modele.Offre;
import sn.isep.marche.modele.Role;
import sn.isep.marche.modele.StockInsuffisantException;
import sn.isep.marche.modele.Utilisateur;

public class PanierService {

    private final PanierDao panierDao = new PanierDaoJdbc();
    private final OffreDao offreDao = new OffreDaoJdbc();

    public void ajouter(long offreId, int quantite) {
        Utilisateur u = Session.exiger(Role.CLIENT);
        if (quantite <= 0) {
            throw new DonneeInvalideException("quantite", "La quantité doit être positive");
        }
        Transaction.executer(c -> {
            Offre o = offreDao.trouverParId(c, offreId);
            if (o == null || !o.isActive()) {
                throw new ElementIntrouvableException("Cette offre n'est pas disponible");
            }
            LignePanier existante = panierDao.trouver(c, u.getId(), offreId);
            int total = quantite + (existante == null ? 0 : existante.getQuantite());
            verifierStock(o, total);
            if (existante == null) {
                panierDao.ajouter(c, u.getId(), offreId, total);
            } else {
                panierDao.modifierQuantite(c, u.getId(), offreId, total);
            }
            return null;
        });
    }

    public void modifier(long offreId, int quantite) {
        Utilisateur u = Session.exiger(Role.CLIENT);
        if (quantite <= 0) {
            retirer(offreId);
            return;
        }
        Transaction.executer(c -> {
            Offre o = offreDao.trouverParId(c, offreId);
            if (o == null) {
                throw new ElementIntrouvableException("Offre introuvable");
            }
            verifierStock(o, quantite);
            panierDao.modifierQuantite(c, u.getId(), offreId, quantite);
            return null;
        });
    }

    public void retirer(long offreId) {
        Utilisateur u = Session.exiger(Role.CLIENT);
        Transaction.executer(c -> {
            panierDao.supprimer(c, u.getId(), offreId);
            return null;
        });
    }

    public void vider() {
        Utilisateur u = Session.exiger(Role.CLIENT);
        Transaction.executer(c -> {
            panierDao.vider(c, u.getId());
            return null;
        });
    }

    public List<LignePanier> contenu() {
        Utilisateur u = Session.exiger(Role.CLIENT);
        return Transaction.lire(c -> panierDao.lister(c, u.getId()));
    }

    public BigDecimal total(List<LignePanier> lignes) {
        BigDecimal total = BigDecimal.ZERO;
        for (LignePanier l : lignes) {
            total = total.add(l.getSousTotal());
        }
        return total;
    }

    private void verifierStock(Offre o, int quantite) {
        if (quantite > o.getStockDisponible()) {
            throw new StockInsuffisantException("Quantité demandée (" + quantite + ") supérieure au stock disponible ("
                    + o.getStockDisponible() + ") pour " + o.getProduitNom());
        }
    }
}
