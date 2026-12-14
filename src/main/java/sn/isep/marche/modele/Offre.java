package sn.isep.marche.modele;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class Offre {

    private Long id;
    private Long produitId;
    private String produitNom;
    private Long boutiqueId;
    private String boutiqueNom;
    private BigDecimal prix;
    private int stockPhysique;
    private int stockReserve;
    private int seuilAlerte;
    private EtatOffre etat = EtatOffre.NEUF;
    private boolean active = true;
    private int version;
    private double noteMoyenne;
    private LocalDateTime dateCreation;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getProduitId() {
        return produitId;
    }

    public void setProduitId(Long produitId) {
        this.produitId = produitId;
    }

    public String getProduitNom() {
        return produitNom;
    }

    public void setProduitNom(String produitNom) {
        this.produitNom = produitNom;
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

    public BigDecimal getPrix() {
        return prix;
    }

    public void setPrix(BigDecimal prix) {
        this.prix = prix;
    }

    public int getStockPhysique() {
        return stockPhysique;
    }

    public void setStockPhysique(int stockPhysique) {
        this.stockPhysique = stockPhysique;
    }

    public int getStockReserve() {
        return stockReserve;
    }

    public void setStockReserve(int stockReserve) {
        this.stockReserve = stockReserve;
    }

    public int getSeuilAlerte() {
        return seuilAlerte;
    }

    public void setSeuilAlerte(int seuilAlerte) {
        this.seuilAlerte = seuilAlerte;
    }

    public EtatOffre getEtat() {
        return etat;
    }

    public void setEtat(EtatOffre etat) {
        this.etat = etat;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    public int getVersion() {
        return version;
    }

    public void setVersion(int version) {
        this.version = version;
    }

    public double getNoteMoyenne() {
        return noteMoyenne;
    }

    public void setNoteMoyenne(double noteMoyenne) {
        this.noteMoyenne = noteMoyenne;
    }

    public LocalDateTime getDateCreation() {
        return dateCreation;
    }

    public void setDateCreation(LocalDateTime dateCreation) {
        this.dateCreation = dateCreation;
    }

    public int getStockDisponible() {
        return stockPhysique - stockReserve;
    }

    public boolean sousSeuil() {
        return getStockDisponible() < seuilAlerte;
    }

    public void reserver(int quantite) {
        if (quantite <= 0) {
            throw new DonneeInvalideException("quantite", "La quantité doit être positive");
        }
        if (quantite > getStockDisponible()) {
            throw new StockInsuffisantException("Stock insuffisant pour " + produitNom + " : " + getStockDisponible() + " disponible(s)");
        }
        stockReserve += quantite;
    }

    public void liberer(int quantite) {
        stockReserve = Math.max(0, stockReserve - quantite);
    }

    public void decrementer(int quantite) {
        if (quantite > stockReserve || quantite > stockPhysique) {
            throw new StockInsuffisantException("Stock réservé insuffisant pour " + produitNom);
        }
        stockReserve -= quantite;
        stockPhysique -= quantite;
    }

    @Override
    public String toString() {
        return produitNom + " (" + boutiqueNom + ")";
    }

}
