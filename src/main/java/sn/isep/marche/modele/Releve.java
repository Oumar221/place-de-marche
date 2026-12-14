package sn.isep.marche.modele;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

public class Releve {

    private String boutiqueNom;
    private String coordonneesReversement;
    private java.time.LocalDate debut;
    private java.time.LocalDate fin;
    private List<LigneReleve> lignes = new ArrayList<>();

    public String getBoutiqueNom() {
        return boutiqueNom;
    }

    public void setBoutiqueNom(String boutiqueNom) {
        this.boutiqueNom = boutiqueNom;
    }

    public String getCoordonneesReversement() {
        return coordonneesReversement;
    }

    public void setCoordonneesReversement(String coordonneesReversement) {
        this.coordonneesReversement = coordonneesReversement;
    }

    public java.time.LocalDate getDebut() {
        return debut;
    }

    public void setDebut(java.time.LocalDate debut) {
        this.debut = debut;
    }

    public java.time.LocalDate getFin() {
        return fin;
    }

    public void setFin(java.time.LocalDate fin) {
        this.fin = fin;
    }

    public List<LigneReleve> getLignes() {
        return lignes;
    }

    public void setLignes(List<LigneReleve> lignes) {
        this.lignes = lignes;
    }

    public BigDecimal getChiffreAffaires() {
        BigDecimal total = BigDecimal.ZERO;
        for (LigneReleve l : lignes) {
            total = total.add(l.getMontantBrut());
        }
        return total;
    }

    public BigDecimal getCommissions() {
        BigDecimal total = BigDecimal.ZERO;
        for (LigneReleve l : lignes) {
            total = total.add(l.getCommission());
        }
        return total;
    }

    public BigDecimal getNetAReverser() {
        return getChiffreAffaires().subtract(getCommissions());
    }

}
