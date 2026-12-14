package sn.isep.marche.service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import sn.isep.marche.dao.CommandeDao;
import sn.isep.marche.dao.CommandeDaoJdbc;
import sn.isep.marche.dao.MouvementStockDao;
import sn.isep.marche.dao.MouvementStockDaoJdbc;
import sn.isep.marche.dao.OffreDao;
import sn.isep.marche.dao.OffreDaoJdbc;
import sn.isep.marche.dao.PaiementDao;
import sn.isep.marche.dao.PaiementDaoJdbc;
import sn.isep.marche.dao.SousCommandeDao;
import sn.isep.marche.dao.SousCommandeDaoJdbc;
import sn.isep.marche.modele.Commande;
import sn.isep.marche.modele.DonneeInvalideException;
import sn.isep.marche.modele.ElementIntrouvableException;
import sn.isep.marche.modele.LigneCommande;
import sn.isep.marche.modele.MouvementStock;
import sn.isep.marche.modele.Offre;
import sn.isep.marche.modele.Paiement;
import sn.isep.marche.modele.PaiementRefuseException;
import sn.isep.marche.modele.Role;
import sn.isep.marche.modele.SousCommande;
import sn.isep.marche.modele.StatutCommande;
import sn.isep.marche.modele.StatutPaiement;
import sn.isep.marche.modele.StatutSousCommande;
import sn.isep.marche.modele.TypeMouvement;
import sn.isep.marche.modele.Utilisateur;
import sn.isep.marche.util.Config;
import sn.isep.marche.util.Journal;

public class PaiementService {

    private final CommandeService commandeService = new CommandeService();
    private final CommandeDao commandeDao = new CommandeDaoJdbc();
    private final SousCommandeDao sousCommandeDao = new SousCommandeDaoJdbc();
    private final PaiementDao paiementDao = new PaiementDaoJdbc();
    private final OffreDao offreDao = new OffreDaoJdbc();
    private final MouvementStockDao mouvementDao = new MouvementStockDaoJdbc();

    public Commande payer(long commandeId) {
        Utilisateur u = Session.exiger(Role.CLIENT);
        Commande cmd = commandeService.detail(commandeId);
        if (!cmd.getClientId().equals(u.getId())) {
            throw new ElementIntrouvableException("Commande introuvable");
        }
        int minutes = Config.getInt("commande.expiration.minutes", 15);
        if (cmd.estExpiree(LocalDateTime.now(), minutes)) {
            commandeService.expirerCommandes(LocalDateTime.now());
            throw new DonneeInvalideException("Le délai de paiement de 15 minutes est dépassé : la commande a expiré");
        }
        if (cmd.getStatut() != StatutCommande.EN_ATTENTE) {
            throw new DonneeInvalideException("Cette commande n'est pas en attente de paiement");
        }
        PasserellePaiement passerelle = Passerelles.paiement();
        String transactionId = passerelle.payer(cmd.getId(), cmd.getMontantTotal());
        Transaction.executer(c -> {
            Paiement p = new Paiement();
            p.setCommandeId(cmd.getId());
            p.setTransactionId(transactionId);
            p.setMontant(cmd.getMontantTotal());
            p.setStatut(StatutPaiement.INITIE);
            p.setPasserelle(passerelle.nom());
            paiementDao.ajouter(c, p);
            return null;
        });
        StatutPaiement statut = passerelle.verifierStatut(transactionId);
        confirmer(transactionId, statut);
        if (statut != StatutPaiement.REUSSI) {
            throw new PaiementRefuseException("Le paiement a été refusé par la passerelle. Vous pouvez réessayer.");
        }
        return commandeService.detail(commandeId);
    }

    public boolean confirmer(String transactionId, StatutPaiement statut) {
        return Transaction.executer(c -> {
            Paiement p = paiementDao.trouverParTransaction(c, transactionId, true);
            if (p == null) {
                throw new ElementIntrouvableException("Transaction inconnue : " + transactionId);
            }
            if (p.getStatut() != StatutPaiement.INITIE) {
                return false;
            }
            if (statut != StatutPaiement.REUSSI) {
                paiementDao.changerStatut(c, p.getId(), StatutPaiement.ECHOUE);
                return true;
            }
            commandeDao.verrouiller(c, p.getCommandeId());
            Commande cmd = commandeService.chargerComplete(c, p.getCommandeId());
            if (cmd.getStatut() != StatutCommande.EN_ATTENTE) {
                Passerelles.paiement().rembourser(transactionId, p.getMontant());
                paiementDao.changerStatut(c, p.getId(), StatutPaiement.REMBOURSE);
                Journal.notification("Paiement reçu pour une commande " + cmd.getStatut() + " : remboursé (" + transactionId + ")");
                return true;
            }
            paiementDao.changerStatut(c, p.getId(), StatutPaiement.REUSSI);
            List<LigneCommande> lignes = new ArrayList<>();
            for (SousCommande sc : cmd.getSousCommandes()) {
                lignes.addAll(sc.getLignes());
            }
            lignes.sort(Comparator.comparing(LigneCommande::getOffreId));
            for (LigneCommande l : lignes) {
                Offre o = offreDao.trouverPourModification(c, l.getOffreId());
                o.decrementer(l.getQuantite());
                offreDao.modifierStock(c, o);
                Caches.FICHES.invalider(o.getProduitId());
                mouvementDao.ajouter(c, new MouvementStock(o.getId(), TypeMouvement.SORTIE, l.getQuantite(), "Vente commande n°" + cmd.getId()));
                StockService.verifierSeuil(o);
            }
            for (SousCommande sc : cmd.getSousCommandes()) {
                sc.changerStatut(StatutSousCommande.PAYEE);
                sousCommandeDao.changerStatut(c, sc.getId(), StatutSousCommande.PAYEE);
                Journal.notification("Nouvelle sous-commande payée n°" + sc.getId() + " pour " + sc.getBoutiqueNom());
            }
            commandeDao.changerStatut(c, cmd.getId(), StatutCommande.PAYEE);
            Journal.notification("Commande n°" + cmd.getId() + " payée (" + transactionId + ")");
            return true;
        });
    }

    public List<Paiement> paiements(long commandeId) {
        Session.exiger();
        return Transaction.lire(c -> paiementDao.listerParCommande(c, commandeId));
    }
}
