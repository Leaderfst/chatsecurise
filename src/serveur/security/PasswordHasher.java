package serveur.security;

import java.security.MessageDigest;

public class PasswordHasher {

    // 🔐 hash SHA-256
    public static String hash(String password) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");

            byte[] encoded = digest.digest(password.getBytes());

            StringBuilder sb = new StringBuilder();

            for (byte b : encoded) {
                String hex = Integer.toHexString(0xff & b);
                if (hex.length() == 1) sb.append('0');
                sb.append(hex);
            }

            return sb.toString();

        } catch (Exception e) {
            throw new RuntimeException("Erreur hash password", e);
        }
    }

    // 🔍 vérification
    public static boolean verify(String password, String hash) {
        return hash(password).equals(hash);
    }
}
