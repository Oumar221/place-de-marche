package sn.isep.marche.modele;

import java.math.BigDecimal;
import java.math.RoundingMode;

public class LigneCommande {

    private Long id;
    private Long sousCommandeId;
    private Long offreId;
    private String produitNom;
    private int quantite;
    private BigDecimal prixUnitaire;
    private BigDecimal tauxCommission;
    private BigDecimal commission;
    private BigDecimal montantNet;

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

    public Long getOffreId() {
        return offreId;
    }

    public void setOffreId(Long offreId) {
        this.offreId = offreId;
    }

    public String getProduitNom() {
        return produitNom;
    }

    public void setProduitNom(String produitNom) {
        this.produitNom = produitNom;
    }

    public int getQuantite() {
        return quantite;
    }

    public void setQuantite(int quantite) {
        this.quantite = quantite;
    }

    public BigDecimal getPrixUnitaire() {
        return prixUnitaire;
    }

    public void setPrixUnitaire(BigDecimal prixUnitaire) {
        this.prixUnitaire = prixUnitaire;
    }

    public BigDecimal getTauxCommission() {
        return tauxCommission;
    }

    public void setTauxCommission(BigDecimal tauxCommission) {
        this.tauxCommission = tauxCommission;
    }

    public BigDecimal getCommission() {
        return commission;
    }

    public void setCommission(BigDecimal commission) {
        this.commission = commission;
    }

    public BigDecimal getMontantNet() {
        return montantNet;
    }

    public void setMontantNet(BigDecimal montantNet) {
        this.montantNet = montantNet;
    }

    public BigDecimal getSousTotal() {
        return prixUnitaire.multiply(BigDecimal.valueOf(quantite));
    }

    public void calculerCommission(BigDecimal taux) {
        this.tauxCommission = taux;
        this.commission = getSousTotal().multiply(taux).setScale(2, RoundingMode.HALF_UP);
        this.montantNet = getSousTotal().subtract(commission);
    }

}
