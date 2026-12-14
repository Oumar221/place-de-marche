package sn.isep.marche.service;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import sn.isep.marche.dao.BoutiqueDao;
import sn.isep.marche.dao.BoutiqueDaoJdbc;
import sn.isep.marche.dao.CommandeDao;
import sn.isep.marche.dao.CommandeDaoJdbc;
import sn.isep.marche.dao.ExpeditionDao;
import sn.isep.marche.dao.ExpeditionDaoJdbc;
import sn.isep.marche.dao.SousCommandeDao;
import sn.isep.marche.dao.SousCommandeDaoJdbc;
import sn.isep.marche.modele.Boutique;
import sn.isep.marche.modele.Commande;
import sn.isep.marche.modele.DonneeInvalideException;
import sn.isep.marche.modele.ElementIntrouvableException;
import sn.isep.marche.modele.EvenementSuivi;
import sn.isep.marche.modele.Expedition;
import sn.isep.marche.modele.Role;
import sn.isep.marche.modele.SousCommande;
import sn.isep.marche.modele.StatutSousCommande;
import sn.isep.marche.modele.StatutSuivi;
import sn.isep.marche.modele.Utilisateur;
import sn.isep.marche.util.Journal;

public class LivraisonService {

    private final CommandeService commandeService = new CommandeService();
    private final SousCommandeDao sousCommandeDao = new SousCommandeDaoJdbc();
    private final CommandeDao commandeDao = new CommandeDaoJdbc();
    private final BoutiqueDao boutiqueDao = new BoutiqueDaoJdbc();
    private final ExpeditionDao expeditionDao = new ExpeditionDaoJdbc();

    public Expedition creerExpedition(long sousCommandeId) {
        Utilisateur u = Session.exiger(Role.VENDEUR);
        Transporteur transporteur = Passerelles.transporteur();
        return Transaction.executer(c -> {
            SousCommande sc = sousCommandeDuVendeur(c, u, sousCommandeId);
            if (expeditionDao.trouverParSousCommande(c, sousCommandeId) != null) {
                throw new DonneeInvalideException("Une expédition existe déjà pour cette sous-commande");
            }
            if (sc.getStatut() == StatutSousCommande.PAYEE) {
                commandeService.appliquerStatut(c, sc, StatutSousCommande.EN_PREPARATION);
            }
            if (sc.getStatut() != StatutSousCommande.EN_PREPARATION) {
                throw new DonneeInvalideException("La sous-commande doit être payée avant l'expédition");
            }
            Expedition e = new Expedition();
            e.setSousCommandeId(sousCommandeId);
            e.setTransporteur(transporteur.nom());
            e.setNumeroSuivi(transporteur.creerNumeroSuivi(sousCommandeId));
            expeditionDao.ajouter(c, e);
            enregistrer(c, e, transporteur.evenementSuivant(e.getNumeroSuivi(), null));
            return expeditionDao.trouverParId(c, e.getId());
        });
    }

    public Expedition avancerSuivi(long sousCommandeId) {
        Utilisateur u = Session.exiger(Role.VENDEUR, Role.ADMIN);
        Transporteur transporteur = Passerelles.transporteur();
        return Transaction.executer(c -> {
            SousCommande sc = u.getRole() == Role.ADMIN ? sousCommandeDao.trouverParId(c, sousCommandeId)
                    : sousCommandeDuVendeur(c, u, sousCommandeId);
            Expedition e = expeditionDao.trouverParSousCommande(c, sousCommandeId);
            if (sc == null || e == null) {
                throw new DonneeInvalideException("Créez d'abord l'expédition de cette sous-commande");
            }
            EvenementSuivi ev = transporteur.evenementSuivant(e.getNumeroSuivi(), e.dernierStatut());
            if (ev == null) {
                throw new DonneeInvalideException("Le colis est déjà livré");
            }
            enregistrer(c, e, ev);
            if (ev.getStatut() == StatutSuivi.EXPEDIEE) {
                commandeService.appliquerStatut(c, sc, StatutSousCommande.EXPEDIEE);
            } else if (ev.getStatut() == StatutSuivi.LIVREE) {
                commandeService.appliquerStatut(c, sc, StatutSousCommande.LIVREE);
            }
            return expeditionDao.trouverParId(c, e.getId());
        });
    }

    public Expedition expedition(long sousCommandeId) {
        Session.exiger();
        return Transaction.lire(c -> expeditionDao.trouverParSousCommande(c, sousCommandeId));
    }

    public List<Expedition> suiviCommande(long commandeId) {
        Utilisateur u = Session.exiger();
        return Transaction.lire(c -> {
            Commande cmd = commandeDao.trouverParId(c, commandeId);
            if (cmd == null || (u.getRole() == Role.CLIENT && !cmd.getClientId().equals(u.getId()))) {
                throw new ElementIntrouvableException("Commande introuvable");
            }
            return expeditionDao.listerParCommande(c, commandeId);
        });
    }

    private void enregistrer(Connection c, Expedition e, EvenementSuivi ev) throws SQLException {
        ev.setExpeditionId(e.getId());
        expeditionDao.ajouterEvenement(c, ev);
        e.getEvenements().add(ev);
        Journal.notification("Suivi " + e.getNumeroSuivi() + " : " + ev.getStatut() + " - " + ev.getCommentaire());
    }

    private SousCommande sousCommandeDuVendeur(Connection c, Utilisateur u, long sousCommandeId) throws SQLException {
        Boutique b = boutiqueDao.trouverParVendeur(c, u.getId());
        SousCommande sc = sousCommandeDao.trouverParId(c, sousCommandeId);
        if (sc == null || b == null || !sc.getBoutiqueId().equals(b.getId())) {
            throw new ElementIntrouvableException("Sous-commande introuvable dans votre boutique");
        }
        return sc;
    }
}
