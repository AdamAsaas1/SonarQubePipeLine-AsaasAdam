package ma.emsi.devops.vulnapp;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.math.BigInteger;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Random;

/**
 * Fonctions "de securite" mal ecrites.
 * ATTENTION : classe volontairement vulnerable (TP SonarQube).
 */
public class SecurityUtils {

    // VULN (S6418) : cle secrete codee en dur
    public static final String API_SECRET_KEY = "VulnApp-Secret-Key-2026-NePasCommiter";

    // VULN (S2245) : java.util.Random n'est pas cryptographiquement sur
    private static final Random RANDOM = new Random();

    private SecurityUtils() {
    }

    /** VULN (S4790) : MD5 est un algorithme de hachage casse pour les mots de passe. */
    public static String hashPassword(String password) {
        try {
            MessageDigest md = MessageDigest.getInstance("MD5");
            byte[] digest = md.digest(password.getBytes(StandardCharsets.UTF_8));
            return String.format("%032x", new BigInteger(1, digest));
        } catch (NoSuchAlgorithmException e) {
            return null;
        }
    }

    /** VULN : jeton de session previsible. */
    public static String generateSessionToken() {
        return Long.toHexString(RANDOM.nextLong());
    }

    /** VULN (Injection de commande, S4721) : l'hote est passe tel quel au shell. */
    public static String ping(String host) throws IOException {
        Process p = Runtime.getRuntime().exec(new String[] {"sh", "-c", "ping -c 1 " + host});
        BufferedReader reader = new BufferedReader(new InputStreamReader(p.getInputStream(), StandardCharsets.UTF_8));
        StringBuilder out = new StringBuilder();
        String line;
        while ((line = reader.readLine()) != null) {
            out.append(line).append('\n');
        }
        return out.toString();
    }

    /** Mauvaise pratique : comparaison de chaines avec == . */
    public static boolean isAdmin(String role) {
        if (role == "admin") {
            return true;
        }
        return false;
    }
}
