package sn.isep.marche.modele;

import java.util.ArrayList;
import java.util.List;

public class Facette {

    private String code;
    private String nom;
    private List<ValeurFacette> valeurs = new ArrayList<>();

    public Facette() {
    }

    public Facette(String code, String nom) {
        this.code = code;
        this.nom = nom;
    }

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public String getNom() {
        return nom;
    }

    public void setNom(String nom) {
        this.nom = nom;
    }

    public List<ValeurFacette> getValeurs() {
        return valeurs;
    }

    public void setValeurs(List<ValeurFacette> valeurs) {
        this.valeurs = valeurs;
    }

}
