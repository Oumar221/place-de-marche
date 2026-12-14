package sn.isep.marche.modele;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

public class Categorie {

    private Long id;
    private String nom;
    private Long parentId;
    private BigDecimal tauxCommission;
    private List<Categorie> enfants = new ArrayList<>();

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getNom() {
        return nom;
    }

    public void setNom(String nom) {
        this.nom = nom;
    }

    public Long getParentId() {
        return parentId;
    }

    public void setParentId(Long parentId) {
        this.parentId = parentId;
    }

    public BigDecimal getTauxCommission() {
        return tauxCommission;
    }

    public void setTauxCommission(BigDecimal tauxCommission) {
        this.tauxCommission = tauxCommission;
    }

    public List<Categorie> getEnfants() {
        return enfants;
    }

    public void setEnfants(List<Categorie> enfants) {
        this.enfants = enfants;
    }

    @Override
    public String toString() {
        return nom;
    }

}
