package sn.isep.marche.modele;

public enum TriRecherche {
    PERTINENCE("Pertinence"),
    PRIX_CROISSANT("Prix croissant"),
    PRIX_DECROISSANT("Prix décroissant"),
    NOUVEAUTE("Nouveautés");

    private final String libelle;

    TriRecherche(String libelle) {
        this.libelle = libelle;
    }

    @Override
    public String toString() {
        return libelle;
    }
}
