package sn.isep.marche.service;

import java.math.BigDecimal;
import java.util.List;
import sn.isep.marche.dao.BoutiqueDao;
import sn.isep.marche.dao.BoutiqueDaoJdbc;
import sn.isep.marche.dao.OffreDao;
import sn.isep.marche.dao.OffreDaoJdbc;
import sn.isep.marche.dao.UtilisateurDao;
import sn.isep.marche.dao.UtilisateurDaoJdbc;
import sn.isep.marche.modele.Boutique;
import sn.isep.marche.modele.DonneeInvalideException;
import sn.isep.marche.modele.ElementIntrouvableException;
import sn.isep.marche.modele.Role;
import sn.isep.marche.modele.StatutBoutique;
import sn.isep.marche.modele.Utilisateur;
import sn.isep.marche.util.Journal;

public class BoutiqueService {

    private final BoutiqueDao boutiqueDao = new BoutiqueDaoJdbc();
    private final OffreDao offreDao = new OffreDaoJdbc();
    private final UtilisateurDao utilisateurDao = new UtilisateurDaoJdbc();

    public Boutique demanderOuverture(String nom, String description, String coordonnees) {
        Utilisateur u = Session.exiger(Role.CLIENT, Role.VENDEUR);
        if (nom == null || nom.isBlank()) {
            throw new DonneeInvalideException("nom", "Le nom de la boutique est obligatoire");
        }
        if (coordonnees == null || coordonnees.isBlank()) {
            throw new DonneeInvalideException("coordonnees", "Les coordonnées de reversement sont obligatoires");
        }
        return Transaction.executer(c -> {
            if (boutiqueDao.trouverParVendeur(c, u.getId()) != null) {
                throw new DonneeInvalideException("Vous avez déjà une boutique");
            }
            Boutique b = new Boutique();
            b.setVendeurId(u.getId());
            b.setNom(nom.trim());
            b.setDescription(description);
            b.setCoordonneesReversement(coordonnees.trim());
            b.setStatut(StatutBoutique.EN_ATTENTE);
            boutiqueDao.ajouter(c, b);
            Journal.notification("Nouvelle demande de boutique : " + b.getNom());
            return b;
        });
    }

    public Boutique maBoutique() {
        Utilisateur u = Session.exiger();
        return Transaction.lire(c -> boutiqueDao.trouverParVendeur(c, u.getId()));
    }

    public List<Boutique> lister(StatutBoutique statut) {
        Session.exiger(Role.ADMIN);
        return Transaction.lire(c -> boutiqueDao.lister(c, statut));
    }

    public void valider(long boutiqueId) {
        Session.exiger(Role.ADMIN);
        Transaction.executer(c -> {
            Boutique b = charger(c, boutiqueId);
            if (b.getStatut() != StatutBoutique.EN_ATTENTE) {
                throw new DonneeInvalideException("Seule une boutique en attente peut être validée");
            }
            boutiqueDao.changerStatut(c, boutiqueId, StatutBoutique.VALIDEE);
            utilisateurDao.changerRole(c, b.getVendeurId(), Role.VENDEUR);
            Journal.notification("Boutique validée : " + b.getNom());
            return null;
        });
    }

    public void suspendre(long boutiqueId) {
        Session.exiger(Role.ADMIN);
        Transaction.executer(c -> {
            Boutique b = charger(c, boutiqueId);
            boutiqueDao.changerStatut(c, boutiqueId, StatutBoutique.SUSPENDUE);
            offreDao.desactiverParBoutique(c, boutiqueId);
            Caches.toutVider();
            Journal.notification("Boutique suspendue : " + b.getNom());
            return null;
        });
    }

    public void reactiver(long boutiqueId) {
        Session.exiger(Role.ADMIN);
        Transaction.executer(c -> {
            Boutique b = charger(c, boutiqueId);
            if (b.getStatut() != StatutBoutique.SUSPENDUE) {
                throw new DonneeInvalideException("Seule une boutique suspendue peut être réactivée");
            }
            boutiqueDao.changerStatut(c, boutiqueId, StatutBoutique.VALIDEE);
            return null;
        });
    }

    public void modifierTaux(long boutiqueId, BigDecimal taux) {
        Session.exiger(Role.ADMIN);
        CommissionService.verifierTaux(taux);
        Transaction.executer(c -> {
            charger(c, boutiqueId);
            boutiqueDao.modifierTaux(c, boutiqueId, taux);
            return null;
        });
    }

    private Boutique charger(java.sql.Connection c, long id) throws java.sql.SQLException {
        Boutique b = boutiqueDao.trouverParId(c, id);
        if (b == null) {
            throw new ElementIntrouvableException("Boutique introuvable");
        }
        return b;
    }
}
