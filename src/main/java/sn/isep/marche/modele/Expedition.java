package sn.isep.marche.modele;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class Expedition {

    private Long id;
    private Long sousCommandeId;
    private String transporteur;
    private String numeroSuivi;
    private LocalDateTime dateCreation;
    private String boutiqueNom;
    private List<EvenementSuivi> evenements = new ArrayList<>();

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getSousCommandeId() {
        return sousCommandeId;
    }

    public void setSousCommandeId(Long sousCommandeId) {
        this.sousCommandeId = sousCommandeId;
    }

    public String getTransporteur() {
        return transporteur;
    }

    public void setTransporteur(String transporteur) {
        this.transporteur = transporteur;
    }

    public String getNumeroSuivi() {
        return numeroSuivi;
    }

    public void setNumeroSuivi(String numeroSuivi) {
        this.numeroSuivi = numeroSuivi;
    }

    public LocalDateTime getDateCreation() {
        return dateCreation;
    }

    public void setDateCreation(LocalDateTime dateCreation) {
        this.dateCreation = dateCreation;
    }

    public String getBoutiqueNom() {
        return boutiqueNom;
    }

    public void setBoutiqueNom(String boutiqueNom) {
        this.boutiqueNom = boutiqueNom;
    }

    public List<EvenementSuivi> getEvenements() {
        return evenements;
    }

    public void setEvenements(List<EvenementSuivi> evenements) {
        this.evenements = evenements;
    }

    public StatutSuivi dernierStatut() {
        return evenements.isEmpty() ? null : evenements.get(evenements.size() - 1).getStatut();
    }

}
