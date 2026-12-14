package sn.isep.marche.service;

import java.util.ArrayList;
import java.util.List;
import sn.isep.marche.dao.RechercheDao;
import sn.isep.marche.dao.RechercheDaoJdbc;
import sn.isep.marche.modele.Categorie;
import sn.isep.marche.modele.CritereRecherche;
import sn.isep.marche.modele.DonneeInvalideException;
import sn.isep.marche.modele.PageRecherche;

public class RechercheService {

    private final RechercheDao rechercheDao = new RechercheDaoJdbc();
    private final CatalogueService catalogueService = new CatalogueService();

    public PageRecherche rechercher(CritereRecherche critere) {
        return rechercher(critere, true);
    }

    public PageRecherche rechercher(CritereRecherche critere, boolean avecFacettes) {
        if (critere.getPrixMin() != null && critere.getPrixMax() != null && critere.getPrixMin().compareTo(critere.getPrixMax()) > 0) {
            throw new DonneeInvalideException("prix", "Le prix minimum dépasse le prix maximum");
        }
        long debut = System.nanoTime();
        List<Long> categories = categories(critere.getCategorieId());
        PageRecherche page = Transaction.lire(c -> {
            PageRecherche p = new PageRecherche();
            p.setResultats(rechercheDao.rechercher(c, critere, categories));
            p.setTotal(rechercheDao.compter(c, critere, categories));
            if (avecFacettes) {
                p.setFacettes(rechercheDao.facettes(c, critere, categories));
            }
            return p;
        });
        page.setPage(critere.getPage());
        page.setTaille(Math.min(50, Math.max(1, critere.getTaille())));
        page.setDureeMs((System.nanoTime() - debut) / 1_000_000);
        return page;
    }

    List<Long> categories(Long categorieId) {
        List<Long> ids = new ArrayList<>();
        if (categorieId == null) {
            return ids;
        }
        for (Categorie racine : catalogueService.arbreCategories()) {
            Categorie trouvee = chercher(racine, categorieId);
            if (trouvee != null) {
                ajouter(trouvee, ids);
            }
        }
        return ids;
    }

    private Categorie chercher(Categorie cat, long id) {
        if (cat.getId() == id) {
            return cat;
        }
        for (Categorie enfant : cat.getEnfants()) {
            Categorie c = chercher(enfant, id);
            if (c != null) {
                return c;
            }
        }
        return null;
    }

    private void ajouter(Categorie cat, List<Long> ids) {
        ids.add(cat.getId());
        for (Categorie enfant : cat.getEnfants()) {
            ajouter(enfant, ids);
        }
    }
}
