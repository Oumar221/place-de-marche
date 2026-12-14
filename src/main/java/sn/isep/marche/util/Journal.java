package sn.isep.marche.util;

import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class Journal {

    private static final String FICHIER = "marche.log";
    private static final DateTimeFormatter FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss");

    private Journal() {
    }

    public static synchronized void ecrire(String type, String message) {
        try (PrintWriter out = new PrintWriter(new FileWriter(FICHIER, true))) {
            out.println(LocalDateTime.now().format(FORMAT) + " [" + type + "] " + message);
        } catch (IOException e) {
            System.err.println("Journal indisponible : " + e.getMessage());
        }
    }

    public static void alerte(String message) {
        ecrire("ALERTE", message);
    }

    public static void notification(String message) {
        ecrire("NOTIFICATION", message);
    }
}
