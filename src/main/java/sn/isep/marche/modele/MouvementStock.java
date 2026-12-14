package sn.isep.marche.modele;

import java.time.LocalDateTime;

public class MouvementStock {

    private Long id;
    private Long offreId;
    private TypeMouvement type;
    private int quantite;
    private String commentaire;
    private LocalDateTime date;

    public MouvementStock() {
    }

    public MouvementStock(Long offreId, TypeMouvement type, int quantite, String commentaire) {
        this.offreId = offreId;
        this.type = type;
        this.quantite = quantite;
        this.commentaire = commentaire;
        this.date = LocalDateTime.now();
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getOffreId() {
        return offreId;
    }

    public void setOffreId(Long offreId) {
        this.offreId = offreId;
    }

    public TypeMouvement getType() {
        return type;
    }

    public void setType(TypeMouvement type) {
        this.type = type;
    }

    public int getQuantite() {
        return quantite;
    }

    public void setQuantite(int quantite) {
        this.quantite = quantite;
    }

    public String getCommentaire() {
        return commentaire;
    }

    public void setCommentaire(String commentaire) {
        this.commentaire = commentaire;
    }

    public LocalDateTime getDate() {
        return date;
    }

    public void setDate(LocalDateTime date) {
        this.date = date;
    }

}
