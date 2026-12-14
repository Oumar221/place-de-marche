package sn.isep.marche.service;

import java.util.List;
import sn.isep.marche.dao.AvisDao;
import sn.isep.marche.dao.AvisDaoJdbc;
import sn.isep.marche.dao.CommandeDao;
import sn.isep.marche.dao.CommandeDaoJdbc;
import sn.isep.marche.dao.LigneCommandeDao;
import sn.isep.marche.dao.LigneCommandeDaoJdbc;
import sn.isep.marche.dao.SousCommandeDao;
import sn.isep.marche.dao.SousCommandeDaoJdbc;
import sn.isep.marche.modele.Avis;
import sn.isep.marche.modele.Commande;
import sn.isep.marche.modele.DonneeInvalideException;
import sn.isep.marche.modele.ElementIntrouvableException;
import sn.isep.marche.modele.LigneCommande;
import sn.isep.marche.modele.Role;
import sn.isep.marche.modele.SousCommande;
import sn.isep.marche.modele.StatutSousCommande;
import sn.isep.marche.modele.Utilisateur;

public class AvisService {

    private final AvisDao avisDao = new AvisDaoJdbc();
    private final LigneCommandeDao ligneDao = new LigneCommandeDaoJdbc();
    private final SousCommandeDao sousCommandeDao = new SousCommandeDaoJdbc();
    private final CommandeDao commandeDao = new CommandeDaoJdbc();

    public Avis laisserAvis(long ligneCommandeId, int note, String commentaire) {
        Utilisateur u = Session.exiger(Role.CLIENT);
        if (note < 1 || note > 5) {
            throw new DonneeInvalideException("note", "La note doit être comprise entre 1 et 5");
        }
        return Transaction.executer(c -> {
            LigneCommande ligne = ligneDao.trouverParId(c, ligneCommandeId);
            if (ligne == null) {
                throw new ElementIntrouvableException("Article introuvable");
            }
            SousCommande sc = sousCommandeDao.trouverParId(c, ligne.getSousCommandeId());
            Commande cmd = commandeDao.trouverParId(c, sc.getCommandeId());
            if (!cmd.getClientId().equals(u.getId())) {
                throw new ElementIntrouvableException("Article introuvable");
            }
            if (sc.getStatut() != StatutSousCommande.LIVREE) {
                throw new DonneeInvalideException("Vous pourrez donner un avis une fois l'article livré");
            }
            if (avisDao.existePourLigne(c, ligneCommandeId)) {
                throw new DonneeInvalideException("Vous avez déjà donné un avis sur cet article");
            }
            Avis a = new Avis();
            a.setLigneCommandeId(ligneCommandeId);
            a.setClientId(u.getId());
            a.setClientNom(u.getNom());
            a.setOffreId(ligne.getOffreId());
            a.setNote(note);
            a.setCommentaire(commentaire == null || commentaire.isBlank() ? null : commentaire.trim());
            avisDao.ajouter(c, a);
            avisDao.recalculerNote(c, ligne.getOffreId());
            Caches.FACETTES.vider();
            return a;
        });
    }

    public List<Avis> avisOffre(long offreId) {
        return Transaction.lire(c -> avisDao.listerParOffre(c, offreId));
    }
}
