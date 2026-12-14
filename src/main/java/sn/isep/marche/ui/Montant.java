package sn.isep.marche.ui;

import java.math.BigDecimal;
import sn.isep.marche.util.Format;

public record Montant(BigDecimal valeur) implements Comparable<Montant> {

    @Override
    public int compareTo(Montant autre) {
        return valeur.compareTo(autre.valeur);
    }

    @Override
    public String toString() {
        return Format.montant(valeur);
    }
}
