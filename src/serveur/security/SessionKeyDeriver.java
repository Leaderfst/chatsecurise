package serveur.security;

import javax.crypto.SecretKey;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import javax.crypto.spec.SecretKeySpec;
import java.security.spec.KeySpec;

/**
 * Dérive une clé AES-256 déterministe depuis le mot de passe utilisateur.
 *
 * POURQUOI : si on génère la clé AES aléatoirement à chaque connexion,
 * les messages chiffrés lors des sessions précédentes deviennent illisibles.
 *
 * SOLUTION : PBKDF2 — la même clé est reconstruite à chaque fois
 * à partir du mot de passe + username (sel fixe par utilisateur).
 *
 * USAGE dans LoginFrame :
 *   SecretKey key = SessionKeyDeriver.derive(password, username);
 *   Session.getInstance().open(user, key, privateKey);
 */
public class SessionKeyDeriver {

    private static final int ITERATIONS  = 65536;
    private static final int KEY_SIZE    = 256;
    private static final String ALGO     = "PBKDF2WithHmacSHA256";

    /**
     * Dérive une clé AES-256 depuis le mot de passe et le username.
     * @param password  mot de passe en clair (jamais stocké)
     * @param username  sert de sel (unique par utilisateur)
     */
    public static SecretKey derive(String password, String username) throws Exception {
        // Sel = username en bytes (fixe mais unique par user)
        byte[] salt = (username + "_chatsecurise_salt").getBytes("UTF-8");

        SecretKeyFactory factory = SecretKeyFactory.getInstance(ALGO);
        KeySpec spec = new PBEKeySpec(
                password.toCharArray(), salt, ITERATIONS, KEY_SIZE);

        byte[] derived = factory.generateSecret(spec).getEncoded();
        return new SecretKeySpec(derived, "AES");
    }
}