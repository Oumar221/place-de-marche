package sn.isep.marche.modele;

import java.math.BigDecimal;

public class LignePanier {

    private Long id;
    private Long clientId;
    private Offre offre;
    private int quantite;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getClientId() {
        return clientId;
    }

    public void setClientId(Long clientId) {
        this.clientId = clientId;
    }

    public Offre getOffre() {
        return offre;
    }

    public void setOffre(Offre offre) {
        this.offre = offre;
    }

    public int getQuantite() {
        return quantite;
    }

    public void setQuantite(int quantite) {
        this.quantite = quantite;
    }

    public BigDecimal getSousTotal() {
        return offre.getPrix().multiply(BigDecimal.valueOf(quantite));
    }

}
