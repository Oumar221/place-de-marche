package sn.isep.marche.modele;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

public class SousCommande {

    private Long id;
    private Long commandeId;
    private Long boutiqueId;
    private String boutiqueNom;
    private StatutSousCommande statut = StatutSousCommande.EN_ATTENTE;
    private BigDecimal montant;
    private List<LigneCommande> lignes = new ArrayList<>();

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getCommandeId() {
        return commandeId;
    }

    public void setCommandeId(Long commandeId) {
        this.commandeId = commandeId;
    }

    public Long getBoutiqueId() {
        return boutiqueId;
    }

    public void setBoutiqueId(Long boutiqueId) {
        this.boutiqueId = boutiqueId;
    }

    public String getBoutiqueNom() {
        return boutiqueNom;
    }

    public void setBoutiqueNom(String boutiqueNom) {
        this.boutiqueNom = boutiqueNom;
    }

    public StatutSousCommande getStatut() {
        return statut;
    }

    public void setStatut(StatutSousCommande statut) {
        this.statut = statut;
    }

    public BigDecimal getMontant() {
        return montant;
    }

    public void setMontant(BigDecimal montant) {
        this.montant = montant;
    }

    public List<LigneCommande> getLignes() {
        return lignes;
    }

    public void setLignes(List<LigneCommande> lignes) {
        this.lignes = lignes;
    }

    public BigDecimal calculerMontant() {
        BigDecimal total = BigDecimal.ZERO;
        for (LigneCommande ligne : lignes) {
            total = total.add(ligne.getSousTotal());
        }
        montant = total;
        return total;
    }

    public void changerStatut(StatutSousCommande nouveau) {
        if (!statut.peutPasserA(nouveau)) {
            throw new TransitionInvalideException("Passage de " + statut + " à " + nouveau + " interdit");
        }
        statut = nouveau;
    }

}
