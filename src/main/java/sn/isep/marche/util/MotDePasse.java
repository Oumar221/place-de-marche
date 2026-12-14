package sn.isep.marche.util;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.security.spec.InvalidKeySpecException;
import java.util.Base64;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

public class MotDePasse {

    private static final int ITERATIONS = 65536;
    private static final int LONGUEUR = 256;
    private static final SecureRandom HASARD = new SecureRandom();

    private MotDePasse() {
    }

    public static String genererSel() {
        byte[] sel = new byte[16];
        HASARD.nextBytes(sel);
        return Base64.getEncoder().encodeToString(sel);
    }

    public static String hacher(String motDePasse, String sel) {
        try {
            PBEKeySpec spec = new PBEKeySpec(motDePasse.toCharArray(), Base64.getDecoder().decode(sel), ITERATIONS, LONGUEUR);
            SecretKeyFactory usine = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256");
            return Base64.getEncoder().encodeToString(usine.generateSecret(spec).getEncoded());
        } catch (NoSuchAlgorithmException | InvalidKeySpecException e) {
            throw new IllegalStateException("Hachage impossible", e);
        }
    }

    public static boolean verifier(String motDePasse, String sel, String hache) {
        byte[] calcule = hacher(motDePasse, sel).getBytes();
        return MessageDigest.isEqual(calcule, hache.getBytes());
    }
}
