package sn.isep.marche.modele;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class Commande {

    private Long id;
    private Long clientId;
    private String clientNom;
    private Long adresseId;
    private StatutCommande statut = StatutCommande.EN_ATTENTE;
    private BigDecimal montantTotal;
    private LocalDateTime dateCreation;
    private List<SousCommande> sousCommandes = new ArrayList<>();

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

    public String getClientNom() {
        return clientNom;
    }

    public void setClientNom(String clientNom) {
        this.clientNom = clientNom;
    }

    public Long getAdresseId() {
        return adresseId;
    }

    public void setAdresseId(Long adresseId) {
        this.adresseId = adresseId;
    }

    public StatutCommande getStatut() {
        return statut;
    }

    public void setStatut(StatutCommande statut) {
        this.statut = statut;
    }

    public BigDecimal getMontantTotal() {
        return montantTotal;
    }

    public void setMontantTotal(BigDecimal montantTotal) {
        this.montantTotal = montantTotal;
    }

    public LocalDateTime getDateCreation() {
        return dateCreation;
    }

    public void setDateCreation(LocalDateTime dateCreation) {
        this.dateCreation = dateCreation;
    }

    public List<SousCommande> getSousCommandes() {
        return sousCommandes;
    }

    public void setSousCommandes(List<SousCommande> sousCommandes) {
        this.sousCommandes = sousCommandes;
    }

    public BigDecimal calculerTotal() {
        BigDecimal total = BigDecimal.ZERO;
        for (SousCommande sc : sousCommandes) {
            total = total.add(sc.calculerMontant());
        }
        montantTotal = total;
        return total;
    }

    public boolean estExpiree(LocalDateTime maintenant, int minutes) {
        return statut == StatutCommande.EN_ATTENTE && dateCreation.plusMinutes(minutes).isBefore(maintenant);
    }

    public boolean peutEtreAnnulee() {
        if (statut != StatutCommande.EN_ATTENTE && statut != StatutCommande.PAYEE) {
            return false;
        }
        for (SousCommande sc : sousCommandes) {
            if (sc.getStatut() == StatutSousCommande.EXPEDIEE || sc.getStatut() == StatutSousCommande.LIVREE) {
                return false;
            }
        }
        return true;
    }

}
