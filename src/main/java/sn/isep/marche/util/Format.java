package sn.isep.marche.util;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class Format {

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter DATE_HEURE = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private Format() {
    }

    public static String montant(BigDecimal montant) {
        if (montant == null) {
            return "";
        }
        DecimalFormatSymbols symboles = new DecimalFormatSymbols();
        symboles.setGroupingSeparator(' ');
        DecimalFormat format = new DecimalFormat("#,##0", symboles);
        return format.format(montant.setScale(0, RoundingMode.HALF_UP)) + " FCFA";
    }

    public static String date(LocalDate date) {
        return date == null ? "" : date.format(DATE);
    }

    public static String date(LocalDateTime date) {
        return date == null ? "" : date.format(DATE);
    }

    public static String dateHeure(LocalDateTime date) {
        return date == null ? "" : date.format(DATE_HEURE);
    }

    public static String taux(BigDecimal taux) {
        return taux == null ? "" : taux.multiply(BigDecimal.valueOf(100)).stripTrailingZeros().toPlainString() + " %";
    }
}
