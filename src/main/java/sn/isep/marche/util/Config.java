package sn.isep.marche.util;

import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

public class Config {

    private static Properties props;

    private Config() {
    }

    public static synchronized String get(String cle) {
        String systeme = System.getProperty(cle);
        if (systeme != null) {
            return systeme;
        }
        if (props == null) {
            charger();
        }
        return props.getProperty(cle);
    }

    public static int getInt(String cle, int defaut) {
        String valeur = get(cle);
        return valeur == null ? defaut : Integer.parseInt(valeur.trim());
    }

    private static void charger() {
        props = new Properties();
        Path externe = Path.of("config.properties");
        try {
            if (Files.exists(externe)) {
                try (InputStream in = new FileInputStream(externe.toFile())) {
                    props.load(in);
                }
            } else {
                try (InputStream in = Config.class.getResourceAsStream("/config.properties")) {
                    if (in == null) {
                        throw new IllegalStateException("config.properties introuvable");
                    }
                    props.load(in);
                }
            }
        } catch (IOException e) {
            throw new IllegalStateException("Lecture de config.properties impossible", e);
        }
    }
}
