package sn.isep.marche.modele;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class Produit {

    private Long id;
    private String nom;
    private String description;
    private String marque;
    private Long categorieId;
    private String categorieNom;
    private LocalDateTime dateCreation;
    private List<AttributProduit> attributs = new ArrayList<>();
    private List<Offre> offres = new ArrayList<>();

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

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getMarque() {
        return marque;
    }

    public void setMarque(String marque) {
        this.marque = marque;
    }

    public Long getCategorieId() {
        return categorieId;
    }

    public void setCategorieId(Long categorieId) {
        this.categorieId = categorieId;
    }

    public String getCategorieNom() {
        return categorieNom;
    }

    public void setCategorieNom(String categorieNom) {
        this.categorieNom = categorieNom;
    }

    public LocalDateTime getDateCreation() {
        return dateCreation;
    }

    public void setDateCreation(LocalDateTime dateCreation) {
        this.dateCreation = dateCreation;
    }

    public List<AttributProduit> getAttributs() {
        return attributs;
    }

    public void setAttributs(List<AttributProduit> attributs) {
        this.attributs = attributs;
    }

    public List<Offre> getOffres() {
        return offres;
    }

    public void setOffres(List<Offre> offres) {
        this.offres = offres;
    }

    @Override
    public String toString() {
        return nom;
    }

}
