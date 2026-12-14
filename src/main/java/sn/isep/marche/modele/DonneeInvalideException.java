package sn.isep.marche.modele;

public class DonneeInvalideException extends MetierException {

    private final String champ;

    public DonneeInvalideException(String message) {
        this(null, message);
    }

    public DonneeInvalideException(String champ, String message) {
        super(message);
        this.champ = champ;
    }

    public String getChamp() {
        return champ;
    }
}
