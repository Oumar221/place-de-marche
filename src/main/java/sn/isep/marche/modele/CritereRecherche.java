package sn.isep.marche.modele;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

public class CritereRecherche {

    private String texte;
    private Long categorieId;
    private BigDecimal prixMin;
    private BigDecimal prixMax;
    private Set<Long> boutiques = new HashSet<>();
    private Set<String> marques = new HashSet<>();
    private Map<String, Set<String>> attributs = new HashMap<>();
    private boolean disponibleSeulement;
    private Integer noteMin;
    private TriRecherche tri = TriRecherche.PERTINENCE;
    private int page;
    private int taille = 20;
    private Long apresId;

    public String getTexte() {
        return texte;
    }

    public void setTexte(String texte) {
        this.texte = texte;
    }

    public Long getCategorieId() {
        return categorieId;
    }

    public void setCategorieId(Long categorieId) {
        this.categorieId = categorieId;
    }

    public BigDecimal getPrixMin() {
        return prixMin;
    }

    public void setPrixMin(BigDecimal prixMin) {
        this.prixMin = prixMin;
    }

    public BigDecimal getPrixMax() {
        return prixMax;
    }

    public void setPrixMax(BigDecimal prixMax) {
        this.prixMax = prixMax;
    }

    public Set<Long> getBoutiques() {
        return boutiques;
    }

    public void setBoutiques(Set<Long> boutiques) {
        this.boutiques = boutiques;
    }

    public Set<String> getMarques() {
        return marques;
    }

    public void setMarques(Set<String> marques) {
        this.marques = marques;
    }

    public Map<String, Set<String>> getAttributs() {
        return attributs;
    }

    public void setAttributs(Map<String, Set<String>> attributs) {
        this.attributs = attributs;
    }

    public boolean isDisponibleSeulement() {
        return disponibleSeulement;
    }

    public void setDisponibleSeulement(boolean disponibleSeulement) {
        this.disponibleSeulement = disponibleSeulement;
    }

    public Integer getNoteMin() {
        return noteMin;
    }

    public void setNoteMin(Integer noteMin) {
        this.noteMin = noteMin;
    }

    public TriRecherche getTri() {
        return tri;
    }

    public void setTri(TriRecherche tri) {
        this.tri = tri;
    }

    public int getPage() {
        return page;
    }

    public void setPage(int page) {
        this.page = page;
    }

    public int getTaille() {
        return taille;
    }

    public void setTaille(int taille) {
        this.taille = taille;
    }

    public Long getApresId() {
        return apresId;
    }

    public void setApresId(Long apresId) {
        this.apresId = apresId;
    }

}
