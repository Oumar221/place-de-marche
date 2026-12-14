package sn.isep.marche.ui;

import java.time.LocalDateTime;
import sn.isep.marche.util.Format;

public record DateAffichee(LocalDateTime valeur) implements Comparable<DateAffichee> {

    @Override
    public int compareTo(DateAffichee autre) {
        return valeur.compareTo(autre.valeur);
    }

    @Override
    public String toString() {
        return Format.dateHeure(valeur);
    }
}
