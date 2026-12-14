package sn.isep.marche.modele;

import java.time.LocalDateTime;

public class EvenementSuivi {

    private Long id;
    private Long expeditionId;
    private StatutSuivi statut;
    private String commentaire;
    private LocalDateTime date;

    public EvenementSuivi() {
    }

    public EvenementSuivi(StatutSuivi statut, String commentaire) {
        this.statut = statut;
        this.commentaire = commentaire;
        this.date = LocalDateTime.now();
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getExpeditionId() {
        return expeditionId;
    }

    public void setExpeditionId(Long expeditionId) {
        this.expeditionId = expeditionId;
    }

    public StatutSuivi getStatut() {
        return statut;
    }

    public void setStatut(StatutSuivi statut) {
        this.statut = statut;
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
