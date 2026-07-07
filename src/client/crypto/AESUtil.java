package client.crypto;

import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.security.SecureRandom;
import java.util.Base64;

/**
 * Utilitaire AES côté client.
 * CORRECTIONS :
 *  - AES/ECB (insécurisé, pas d'IV) → AES-256-CBC → AES-256-GCM (authentifié)
 *  - GCM ajoute un tag d'authentification de 128 bits au ciphertext :
 *    toute altération (IV ou contenu) fait échouer decrypt() — contrairement
 *    à CBC, malléable sans détection
 *  - Nonce de 12 octets (taille recommandée GCM), aléatoire par message ;
 *    ne JAMAIS réutiliser un nonce avec la même clé
 *  - Taille de clé : 128 bits → 256 bits (conforme au schéma SQL et CDC)
 */
public class AESUtil {

    private static final String ALGORITHM    = "AES/GCM/NoPadding";
    private static final int    KEY_SIZE     = 256;
    private static final int    IV_SIZE      = 12;  // nonce GCM (96 bits recommandés)
    private static final int    TAG_LENGTH   = 128; // bits, accolé au ciphertext par JCA

    // ─── Génération clé AES-256 ───────────────────────────────────
    public static SecretKey generateKey() throws Exception {
        KeyGenerator generator = KeyGenerator.getInstance("AES");
        generator.init(KEY_SIZE, new SecureRandom());
        return generator.generateKey();
    }

    // ─── Générer un nonce aléatoire ───────────────────────────────
    public static byte[] generateIv() {
        byte[] iv = new byte[IV_SIZE];
        new SecureRandom().nextBytes(iv);
        return iv;
    }

    // ─── Chiffrement AES-256-GCM ──────────────────────────────────
    // Retourne le texte chiffré (+ tag d'authentification) en Base64
    public static String encrypt(String data, SecretKey key, byte[] iv) throws Exception {
        Cipher cipher = Cipher.getInstance(ALGORITHM);
        cipher.init(Cipher.ENCRYPT_MODE, key, new GCMParameterSpec(TAG_LENGTH, iv));
        byte[] encrypted = cipher.doFinal(data.getBytes("UTF-8"));
        return Base64.getEncoder().encodeToString(encrypted);
    }

    // ─── Déchiffrement AES-256-GCM ────────────────────────────────
    // Lève AEADBadTagException si le contenu ou le nonce a été altéré
    public static String decrypt(String encryptedData, SecretKey key, byte[] iv) throws Exception {
        Cipher cipher = Cipher.getInstance(ALGORITHM);
        cipher.init(Cipher.DECRYPT_MODE, key, new GCMParameterSpec(TAG_LENGTH, iv));
        byte[] decoded = Base64.getDecoder().decode(encryptedData);
        return new String(cipher.doFinal(decoded), "UTF-8");
    }

    // ─── Convertir IV en String hexadécimal (pour stockage DB) ────
    public static String ivToHex(byte[] iv) {
        StringBuilder sb = new StringBuilder();
        for (byte b : iv) sb.append(String.format("%02x", b));
        return sb.toString();
    }

    // ─── Convertir String hex → IV bytes ─────────────────────────
    public static byte[] hexToIv(String hex) {
        int len = hex.length();
        byte[] data = new byte[len / 2];
        for (int i = 0; i < len; i += 2)
            data[i / 2] = (byte) ((Character.digit(hex.charAt(i), 16) << 4)
                    + Character.digit(hex.charAt(i + 1), 16));
        return data;
    }

    // ─── Clé ↔ String Base64 (pour transport réseau) ─────────────
    public static String keyToString(SecretKey key) {
        return Base64.getEncoder().encodeToString(key.getEncoded());
    }

    public static SecretKey stringToKey(String keyStr) {
        byte[] decoded = Base64.getDecoder().decode(keyStr);
        return new SecretKeySpec(decoded, 0, decoded.length, "AES");
    }
}