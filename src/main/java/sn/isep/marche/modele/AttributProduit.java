package sn.isep.marche.modele;

public class AttributProduit {

    private Long id;
    private Long produitId;
    private String nom;
    private String valeur;

    public AttributProduit() {
    }

    public AttributProduit(String nom, String valeur) {
        this.nom = nom;
        this.valeur = valeur;
    }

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

    public String getNom() {
        return nom;
    }

    public void setNom(String nom) {
        this.nom = nom;
    }

    public String getValeur() {
        return valeur;
    }

    public void setValeur(String valeur) {
        this.valeur = valeur;
    }

}
