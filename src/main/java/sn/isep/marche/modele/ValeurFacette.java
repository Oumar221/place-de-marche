package sn.isep.marche.modele;

public class ValeurFacette {

    private String valeur;
    private String libelle;
    private int nombre;

    public ValeurFacette() {
    }

    public ValeurFacette(String valeur, String libelle, int nombre) {
        this.valeur = valeur;
        this.libelle = libelle;
        this.nombre = nombre;
    }

    public String getValeur() {
        return valeur;
    }

    public void setValeur(String valeur) {
        this.valeur = valeur;
    }

    public String getLibelle() {
        return libelle;
    }

    public void setLibelle(String libelle) {
        this.libelle = libelle;
    }

    public int getNombre() {
        return nombre;
    }

    public void setNombre(int nombre) {
        this.nombre = nombre;
    }

    @Override
    public String toString() {
        return libelle + " (" + nombre + ")";
    }

}
