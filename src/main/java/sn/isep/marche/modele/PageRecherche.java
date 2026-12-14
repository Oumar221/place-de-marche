package sn.isep.marche.modele;

import java.util.ArrayList;
import java.util.List;

public class PageRecherche {

    private List<ResultatRecherche> resultats = new ArrayList<>();
    private List<Facette> facettes = new ArrayList<>();
    private int total;
    private int page;
    private int taille;
    private long dureeMs;

    public List<ResultatRecherche> getResultats() {
        return resultats;
    }

    public void setResultats(List<ResultatRecherche> resultats) {
        this.resultats = resultats;
    }

    public List<Facette> getFacettes() {
        return facettes;
    }

    public void setFacettes(List<Facette> facettes) {
        this.facettes = facettes;
    }

    public int getTotal() {
        return total;
    }

    public void setTotal(int total) {
        this.total = total;
    }

    public int getPage() {
        return page;
    }

    public void setPage(int page) {
        this.page = page;
    }

    public int getTaille() {
        return taille;
    }

    public void setTaille(int taille) {
        this.taille = taille;
    }

    public long getDureeMs() {
        return dureeMs;
    }

    public void setDureeMs(long dureeMs) {
        this.dureeMs = dureeMs;
    }

    public int getNombrePages() {
        return Math.max(1, (total + taille - 1) / taille);
    }

}
