package sn.isep.marche.service;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import sn.isep.marche.dao.AdresseDao;
import sn.isep.marche.dao.AdresseDaoJdbc;
import sn.isep.marche.dao.BoutiqueDao;
import sn.isep.marche.dao.BoutiqueDaoJdbc;
import sn.isep.marche.dao.CommandeDao;
import sn.isep.marche.dao.CommandeDaoJdbc;
import sn.isep.marche.dao.LigneCommandeDao;
import sn.isep.marche.dao.LigneCommandeDaoJdbc;
import sn.isep.marche.dao.MouvementStockDao;
import sn.isep.marche.dao.MouvementStockDaoJdbc;
import sn.isep.marche.dao.OffreDao;
import sn.isep.marche.dao.OffreDaoJdbc;
import sn.isep.marche.dao.PaiementDao;
import sn.isep.marche.dao.PaiementDaoJdbc;
import sn.isep.marche.dao.PanierDao;
import sn.isep.marche.dao.PanierDaoJdbc;
import sn.isep.marche.dao.SousCommandeDao;
import sn.isep.marche.dao.SousCommandeDaoJdbc;
import sn.isep.marche.modele.Adresse;
import sn.isep.marche.modele.Boutique;
import sn.isep.marche.modele.Commande;
import sn.isep.marche.modele.DonneeInvalideException;
import sn.isep.marche.modele.ElementIntrouvableException;
import sn.isep.marche.modele.LigneCommande;
import sn.isep.marche.modele.LignePanier;
import sn.isep.marche.modele.MouvementStock;
import sn.isep.marche.modele.Offre;
import sn.isep.marche.modele.Paiement;
import sn.isep.marche.modele.PaiementRefuseException;
import sn.isep.marche.modele.Role;
import sn.isep.marche.modele.StatutPaiement;
import sn.isep.marche.modele.StatutCommande;
import sn.isep.marche.modele.StatutSousCommande;
import sn.isep.marche.modele.SousCommande;
import sn.isep.marche.modele.TypeMouvement;
import sn.isep.marche.modele.Utilisateur;
import sn.isep.marche.util.Config;
import sn.isep.marche.util.Journal;

public class CommandeService {

    private final CommandeDao commandeDao = new CommandeDaoJdbc();
    private final SousCommandeDao sousCommandeDao = new SousCommandeDaoJdbc();
    private final LigneCommandeDao ligneDao = new LigneCommandeDaoJdbc();
    private final PanierDao panierDao = new PanierDaoJdbc();
    private final OffreDao offreDao = new OffreDaoJdbc();
    private final AdresseDao adresseDao = new AdresseDaoJdbc();
    private final BoutiqueDao boutiqueDao = new BoutiqueDaoJdbc();
    private final MouvementStockDao mouvementDao = new MouvementStockDaoJdbc();
    private final PaiementDao paiementDao = new PaiementDaoJdbc();
    private final CommissionService commissionService = new CommissionService();

    public Commande validerPanier(long adresseId) {
        Utilisateur u = Session.exiger(Role.CLIENT);
        return Transaction.executer(c -> {
            Adresse adresse = adresseDao.trouverParId(c, adresseId);
            if (adresse == null || !adresse.getUtilisateurId().equals(u.getId())) {
                throw new DonneeInvalideException("adresse", "Choisissez une adresse de livraison");
            }
            List<LignePanier> panier = panierDao.lister(c, u.getId());
            if (panier.isEmpty()) {
                throw new DonneeInvalideException("Votre panier est vide");
            }
            panier.sort(Comparator.comparing(l -> l.getOffre().getId()));

            Map<Long, SousCommande> parBoutique = new LinkedHashMap<>();
            for (LignePanier lp : panier) {
                Offre o = offreDao.trouverPourModification(c, lp.getOffre().getId());
                if (o == null || !o.isActive()) {
                    throw new DonneeInvalideException("L'offre « " + lp.getOffre().getProduitNom() + " » n'est plus disponible");
                }
                o.reserver(lp.getQuantite());
                offreDao.modifierStock(c, o);
                Caches.FICHES.invalider(o.getProduitId());
                mouvementDao.ajouter(c, new MouvementStock(o.getId(), TypeMouvement.RESERVATION, lp.getQuantite(), "Réservation commande"));
                StockService.verifierSeuil(o);

                LigneCommande ligne = new LigneCommande();
                ligne.setOffreId(o.getId());
                ligne.setProduitNom(o.getProduitNom());
                ligne.setQuantite(lp.getQuantite());
                ligne.setPrixUnitaire(o.getPrix());
                ligne.calculerCommission(commissionService.tauxApplicable(c, o.getBoutiqueId(), o.getProduitId()));

                SousCommande sc = parBoutique.computeIfAbsent(o.getBoutiqueId(), id -> {
                    SousCommande nouvelle = new SousCommande();
                    nouvelle.setBoutiqueId(id);
                    nouvelle.setBoutiqueNom(o.getBoutiqueNom());
                    return nouvelle;
                });
                sc.getLignes().add(ligne);
            }

            Commande cmd = new Commande();
            cmd.setClientId(u.getId());
            cmd.setClientNom(u.getNom());
            cmd.setAdresseId(adresseId);
            cmd.setDateCreation(LocalDateTime.now());
            cmd.getSousCommandes().addAll(parBoutique.values());
            cmd.calculerTotal();
            commandeDao.ajouter(c, cmd);

            for (SousCommande sc : cmd.getSousCommandes()) {
                sc.setCommandeId(cmd.getId());
                sousCommandeDao.ajouter(c, sc);
                for (LigneCommande ligne : sc.getLignes()) {
                    ligne.setSousCommandeId(sc.getId());
                    ligneDao.ajouter(c, ligne);
                }
            }
            panierDao.vider(c, u.getId());
            Journal.notification("Commande n°" + cmd.getId() + " créée pour " + u.getEmail());
            return cmd;
        });
    }

    public List<Commande> mesCommandes() {
        Utilisateur u = Session.exiger(Role.CLIENT);
        return Transaction.lire(c -> commandeDao.listerParClient(c, u.getId()));
    }

    public Commande detail(long commandeId) {
        Utilisateur u = Session.exiger();
        return Transaction.lire(c -> {
            Commande cmd = chargerComplete(c, commandeId);
            if (u.getRole() != Role.ADMIN && !cmd.getClientId().equals(u.getId())) {
                throw new ElementIntrouvableException("Commande introuvable");
            }
            return cmd;
        });
    }

    public List<SousCommande> sousCommandesVendeur() {
        Utilisateur u = Session.exiger(Role.VENDEUR);
        return Transaction.lire(c -> {
            Boutique b = boutiqueDao.trouverParVendeur(c, u.getId());
            if (b == null) {
                return new ArrayList<>();
            }
            List<SousCommande> liste = sousCommandeDao.listerParBoutique(c, b.getId());
            rattacherLignes(c, liste);
            return liste;
        });
    }

    public void changerStatutSousCommande(long sousCommandeId, StatutSousCommande nouveau) {
        Utilisateur u = Session.exiger(Role.VENDEUR);
        Transaction.executer(c -> {
            SousCommande sc = sousCommandeDao.trouverParId(c, sousCommandeId);
            Boutique b = boutiqueDao.trouverParVendeur(c, u.getId());
            if (sc == null || b == null || !sc.getBoutiqueId().equals(b.getId())) {
                throw new ElementIntrouvableException("Sous-commande introuvable dans votre boutique");
            }
            appliquerStatut(c, sc, nouveau);
            return null;
        });
    }

    void appliquerStatut(Connection c, SousCommande sc, StatutSousCommande nouveau) throws SQLException {
        sc.changerStatut(nouveau);
        sousCommandeDao.changerStatut(c, sc.getId(), nouveau);
        mettreAJourStatutCommande(c, sc.getCommandeId());
    }

    void mettreAJourStatutCommande(Connection c, long commandeId) throws SQLException {
        Commande cmd = commandeDao.trouverParId(c, commandeId);
        List<SousCommande> liste = sousCommandeDao.listerParCommande(c, commandeId);
        boolean toutesLivrees = !liste.isEmpty();
        for (SousCommande sc : liste) {
            if (sc.getStatut() != StatutSousCommande.LIVREE) {
                toutesLivrees = false;
            }
        }
        if (toutesLivrees && cmd.getStatut() != StatutCommande.LIVREE) {
            commandeDao.changerStatut(c, commandeId, StatutCommande.LIVREE);
        }
    }

    public Commande annuler(long commandeId) {
        Utilisateur u = Session.exiger(Role.CLIENT);
        return Transaction.executer(c -> {
            commandeDao.verrouiller(c, commandeId);
            Commande cmd = chargerComplete(c, commandeId);
            if (!cmd.getClientId().equals(u.getId())) {
                throw new ElementIntrouvableException("Commande introuvable");
            }
            if (!cmd.peutEtreAnnulee()) {
                throw new DonneeInvalideException("Cette commande ne peut plus être annulée");
            }
            boolean payee = cmd.getStatut() == StatutCommande.PAYEE;
            remettreStock(c, cmd, payee, "Annulation commande");
            for (SousCommande sc : cmd.getSousCommandes()) {
                sousCommandeDao.changerStatut(c, sc.getId(), StatutSousCommande.ANNULEE);
            }
            StatutCommande statut = payee ? rembourser(c, cmd) : StatutCommande.ANNULEE;
            commandeDao.changerStatut(c, cmd.getId(), statut);
            cmd.setStatut(statut);
            Journal.notification("Commande n°" + cmd.getId() + " annulée");
            return cmd;
        });
    }

    StatutCommande rembourser(Connection c, Commande cmd) throws SQLException {
        PasserellePaiement passerelle = Passerelles.paiement();
        for (Paiement p : paiementDao.listerParCommande(c, cmd.getId())) {
            if (p.getStatut() == StatutPaiement.REUSSI) {
                if (!passerelle.rembourser(p.getTransactionId(), p.getMontant())) {
                    throw new PaiementRefuseException("Le remboursement a été refusé par la passerelle");
                }
                paiementDao.changerStatut(c, p.getId(), StatutPaiement.REMBOURSE);
                Journal.notification("Remboursement de " + p.getMontant() + " FCFA pour la commande n°" + cmd.getId());
            }
        }
        return StatutCommande.REMBOURSEE;
    }

    public int expirerCommandes(LocalDateTime maintenant) {
        int minutes = Config.getInt("commande.expiration.minutes", 15);
        List<Long> ids = Transaction.lire(c -> commandeDao.listerEnAttenteAvant(c, maintenant.minusMinutes(minutes)));
        int nombre = 0;
        for (Long id : ids) {
            boolean expiree = Transaction.executer(c -> {
                commandeDao.verrouiller(c, id);
                Commande cmd = chargerComplete(c, id);
                if (!cmd.estExpiree(maintenant, minutes)) {
                    return false;
                }
                remettreStock(c, cmd, false, "Expiration commande");
                for (SousCommande sc : cmd.getSousCommandes()) {
                    sousCommandeDao.changerStatut(c, sc.getId(), StatutSousCommande.ANNULEE);
                }
                commandeDao.changerStatut(c, id, StatutCommande.EXPIREE);
                Journal.notification("Commande n°" + id + " expirée");
                return true;
            });
            if (expiree) {
                nombre++;
            }
        }
        return nombre;
    }

    void remettreStock(Connection c, Commande cmd, boolean dejaPayee, String motif) throws SQLException {
        List<LigneCommande> lignes = new ArrayList<>();
        for (SousCommande sc : cmd.getSousCommandes()) {
            lignes.addAll(sc.getLignes());
        }
        lignes.sort(Comparator.comparing(LigneCommande::getOffreId));
        for (LigneCommande l : lignes) {
            Offre o = offreDao.trouverPourModification(c, l.getOffreId());
            Caches.FICHES.invalider(o.getProduitId());
            if (dejaPayee) {
                o.setStockPhysique(o.getStockPhysique() + l.getQuantite());
                offreDao.modifierStock(c, o);
                mouvementDao.ajouter(c, new MouvementStock(o.getId(), TypeMouvement.ENTREE, l.getQuantite(), motif));
            } else {
                o.liberer(l.getQuantite());
                offreDao.modifierStock(c, o);
                mouvementDao.ajouter(c, new MouvementStock(o.getId(), TypeMouvement.LIBERATION, l.getQuantite(), motif));
            }
        }
    }

    Commande chargerComplete(Connection c, long commandeId) throws SQLException {
        Commande cmd = commandeDao.trouverParId(c, commandeId);
        if (cmd == null) {
            throw new ElementIntrouvableException("Commande introuvable");
        }
        List<SousCommande> liste = sousCommandeDao.listerParCommande(c, commandeId);
        rattacherLignes(c, liste);
        cmd.setSousCommandes(liste);
        return cmd;
    }

    private void rattacherLignes(Connection c, List<SousCommande> liste) throws SQLException {
        List<Long> ids = new ArrayList<>();
        Map<Long, SousCommande> parId = new LinkedHashMap<>();
        for (SousCommande sc : liste) {
            ids.add(sc.getId());
            parId.put(sc.getId(), sc);
            sc.getLignes().clear();
        }
        for (LigneCommande l : ligneDao.listerParSousCommandes(c, ids)) {
            parId.get(l.getSousCommandeId()).getLignes().add(l);
        }
    }

    public Adresse adresse(long adresseId) {
        Session.exiger();
        return Transaction.lire(c -> adresseDao.trouverParId(c, adresseId));
    }

    public Commande commandePourVendeur(long sousCommandeId) {
        Utilisateur u = Session.exiger(Role.VENDEUR);
        return Transaction.lire(c -> {
            SousCommande sc = sousCommandeDao.trouverParId(c, sousCommandeId);
            Boutique b = boutiqueDao.trouverParVendeur(c, u.getId());
            if (sc == null || b == null || !sc.getBoutiqueId().equals(b.getId())) {
                throw new ElementIntrouvableException("Sous-commande introuvable dans votre boutique");
            }
            sc.setLignes(ligneDao.listerParSousCommande(c, sc.getId()));
            Commande cmd = commandeDao.trouverParId(c, sc.getCommandeId());
            cmd.setSousCommandes(new ArrayList<>(List.of(sc)));
            return cmd;
        });
    }

    public BigDecimal totalCommissions(Commande cmd) {
        BigDecimal total = BigDecimal.ZERO;
        for (SousCommande sc : cmd.getSousCommandes()) {
            for (LigneCommande l : sc.getLignes()) {
                total = total.add(l.getCommission());
            }
        }
        return total;
    }
}
