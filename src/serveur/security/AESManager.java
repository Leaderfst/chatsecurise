package serveur.security;

import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.security.SecureRandom;
import java.util.Base64;

/**
 * Gestionnaire AES côté serveur.
 * CORRECTIONS :
 *  - AES/ECB (insécurisé) → AES-256-CBC → AES-256-GCM (authentifié)
 *  - GCM : tag d'authentification 128 bits, toute altération fait échouer decrypt()
 *  - Nonce 12 octets aléatoire par chiffrement (jamais réutilisé avec la même clé)
 *  - Taille clé : 128 → 256 bits
 */
public class AESManager {

    private static final String ALGORITHM  = "AES/GCM/NoPadding";
    private static final int    KEY_SIZE   = 256;
    private static final int    IV_SIZE    = 12;  // nonce GCM (96 bits recommandés)
    private static final int    TAG_LENGTH = 128; // bits

    public static SecretKey generateKey() throws Exception {
        KeyGenerator gen = KeyGenerator.getInstance("AES");
        gen.init(KEY_SIZE, new SecureRandom());
        return gen.generateKey();
    }

    public static byte[] generateIv() {
        byte[] iv = new byte[IV_SIZE];
        new SecureRandom().nextBytes(iv);
        return iv;
    }

    public static String encrypt(String data, SecretKey key, byte[] iv) throws Exception {
        Cipher cipher = Cipher.getInstance(ALGORITHM);
        cipher.init(Cipher.ENCRYPT_MODE, key, new GCMParameterSpec(TAG_LENGTH, iv));
        return Base64.getEncoder().encodeToString(cipher.doFinal(data.getBytes("UTF-8")));
    }

    public static String decrypt(String encryptedData, SecretKey key, byte[] iv) throws Exception {
        Cipher cipher = Cipher.getInstance(ALGORITHM);
        cipher.init(Cipher.DECRYPT_MODE, key, new GCMParameterSpec(TAG_LENGTH, iv));
        return new String(cipher.doFinal(Base64.getDecoder().decode(encryptedData)), "UTF-8");
    }

    public static String ivToHex(byte[] iv) {
        StringBuilder sb = new StringBuilder();
        for (byte b : iv) sb.append(String.format("%02x", b));
        return sb.toString();
    }

    public static byte[] hexToIv(String hex) {
        int len = hex.length();
        byte[] data = new byte[len / 2];
        for (int i = 0; i < len; i += 2)
            data[i / 2] = (byte) ((Character.digit(hex.charAt(i), 16) << 4)
                    + Character.digit(hex.charAt(i + 1), 16));
        return data;
    }

    public static String keyToString(SecretKey key) {
        return Base64.getEncoder().encodeToString(key.getEncoded());
    }

    public static SecretKey stringToKey(String keyStr) {
        byte[] decoded = Base64.getDecoder().decode(keyStr);
        return new SecretKeySpec(decoded, 0, decoded.length, "AES");
    }
}