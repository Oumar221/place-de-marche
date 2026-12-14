package sn.isep.marche.modele;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class Boutique {

    private Long id;
    private Long vendeurId;
    private String vendeurNom;
    private String nom;
    private String description;
    private String coordonneesReversement;
    private StatutBoutique statut;
    private BigDecimal tauxCommission;
    private LocalDateTime dateCreation;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getVendeurId() {
        return vendeurId;
    }

    public void setVendeurId(Long vendeurId) {
        this.vendeurId = vendeurId;
    }

    public String getVendeurNom() {
        return vendeurNom;
    }

    public void setVendeurNom(String vendeurNom) {
        this.vendeurNom = vendeurNom;
    }

    public String getNom() {
        return nom;
    }

    public void setNom(String nom) {
        this.nom = nom;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getCoordonneesReversement() {
        return coordonneesReversement;
    }

    public void setCoordonneesReversement(String coordonneesReversement) {
        this.coordonneesReversement = coordonneesReversement;
    }

    public StatutBoutique getStatut() {
        return statut;
    }

    public void setStatut(StatutBoutique statut) {
        this.statut = statut;
    }

    public BigDecimal getTauxCommission() {
        return tauxCommission;
    }

    public void setTauxCommission(BigDecimal tauxCommission) {
        this.tauxCommission = tauxCommission;
    }

    public LocalDateTime getDateCreation() {
        return dateCreation;
    }

    public void setDateCreation(LocalDateTime dateCreation) {
        this.dateCreation = dateCreation;
    }

    public boolean estValidee() {
        return statut == StatutBoutique.VALIDEE;
    }

    @Override
    public String toString() {
        return nom;
    }

}
