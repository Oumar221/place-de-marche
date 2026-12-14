package sn.isep.marche.service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import sn.isep.marche.dao.BoutiqueDao;
import sn.isep.marche.dao.BoutiqueDaoJdbc;
import sn.isep.marche.dao.OffreDao;
import sn.isep.marche.dao.OffreDaoJdbc;
import sn.isep.marche.dao.ReleveDao;
import sn.isep.marche.dao.ReleveDaoJdbc;
import sn.isep.marche.modele.Boutique;
import sn.isep.marche.modele.DonneeInvalideException;
import sn.isep.marche.modele.ElementIntrouvableException;
import sn.isep.marche.modele.Releve;
import sn.isep.marche.modele.Role;
import sn.isep.marche.modele.StatutBoutique;
import sn.isep.marche.modele.Utilisateur;

public class ReleveService {

    private final ReleveDao releveDao = new ReleveDaoJdbc();
    private final BoutiqueDao boutiqueDao = new BoutiqueDaoJdbc();
    private final OffreDao offreDao = new OffreDaoJdbc();

    public Releve releveVendeur(LocalDate debut, LocalDate fin) {
        Utilisateur u = Session.exiger(Role.VENDEUR);
        Boutique b = Transaction.lire(c -> boutiqueDao.trouverParVendeur(c, u.getId()));
        if (b == null) {
            throw new ElementIntrouvableException("Vous n'avez pas de boutique");
        }
        return releve(b, debut, fin);
    }

    public Releve releveBoutique(long boutiqueId, LocalDate debut, LocalDate fin) {
        Session.exiger(Role.ADMIN);
        Boutique b = Transaction.lire(c -> boutiqueDao.trouverParId(c, boutiqueId));
        if (b == null) {
            throw new ElementIntrouvableException("Boutique introuvable");
        }
        return releve(b, debut, fin);
    }

    private Releve releve(Boutique b, LocalDate debut, LocalDate fin) {
        if (debut == null || fin == null || fin.isBefore(debut)) {
            throw new DonneeInvalideException("periode", "Période invalide : la date de fin doit suivre la date de début");
        }
        Releve r = new Releve();
        r.setBoutiqueNom(b.getNom());
        r.setCoordonneesReversement(b.getCoordonneesReversement());
        r.setDebut(debut);
        r.setFin(fin);
        r.setLignes(Transaction.lire(c -> releveDao.lignesVendues(c, b.getId(), debut.atStartOfDay(), fin.plusDays(1).atStartOfDay())));
        return r;
    }

    public Map<String, Object> tableauDeBordVendeur() {
        Utilisateur u = Session.exiger(Role.VENDEUR);
        return Transaction.lire(c -> {
            Map<String, Object> tdb = new LinkedHashMap<>();
            Boutique b = boutiqueDao.trouverParVendeur(c, u.getId());
            if (b == null) {
                tdb.put("aTraiter", 0);
                tdb.put("sousSeuil", new ArrayList<>());
                tdb.put("caMois", BigDecimal.ZERO);
                return tdb;
            }
            LocalDate debutMois = LocalDate.now().withDayOfMonth(1);
            tdb.put("aTraiter", releveDao.compterSousCommandesATraiter(c, b.getId()));
            tdb.put("sousSeuil", offreDao.listerSousSeuil(c, b.getId()));
            tdb.put("caMois", releveDao.chiffreAffaires(c, b.getId(), debutMois.atStartOfDay(), debutMois.plusMonths(1).atStartOfDay()));
            return tdb;
        });
    }

    public Map<String, Object> tableauDeBordAdmin() {
        Session.exiger(Role.ADMIN);
        return Transaction.lire(c -> {
            Map<String, Object> tdb = new LinkedHashMap<>();
            LocalDate debutMois = LocalDate.now().withDayOfMonth(1);
            List<Boutique> enAttente = boutiqueDao.lister(c, StatutBoutique.EN_ATTENTE);
            tdb.put("enAttente", enAttente);
            tdb.put("commissionsMois", releveDao.commissionsPercues(c, debutMois.atStartOfDay(), debutMois.plusMonths(1).atStartOfDay()));
            tdb.put("commissionsTotal", releveDao.commissionsPercues(c, LocalDate.of(2000, 1, 1).atStartOfDay(), LocalDate.now().plusDays(1).atStartOfDay()));
            return tdb;
        });
    }
}
