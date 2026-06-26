package serveur.security;

import serveur.util.LoggerUtil;

import javax.crypto.Cipher;
import java.security.*;
import java.security.spec.PKCS8EncodedKeySpec;
import java.security.spec.X509EncodedKeySpec;
import java.util.Base64;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Gestion des clés RSA.
 * CORRECTIONS :
 *  - HashMap non thread-safe → ConcurrentHashMap
 *  - Ajout publicKeyToString / stringToPublicKey (Base64) pour stockage en DB
 *  - Ajout chiffrement RSA d'une clé AES (pour SESSION_KEY)
 *  - Ajout déchiffrement RSA
 */
public class RSAKeyManager {

    private static final ConcurrentHashMap<String, PublicKey> publicKeys = new ConcurrentHashMap<>();

    // ─── Génération paire RSA-2048 ────────────────────────────────
    public static KeyPair generateKeyPair() throws Exception {
        KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
        generator.initialize(2048, new SecureRandom());
        return generator.generateKeyPair();
    }

    // ─── Stockage clé publique en mémoire ─────────────────────────
    public static void addPublicKey(String username, PublicKey key) {
        publicKeys.put(username, key);
    }

    public static PublicKey getPublicKey(String username) {
        return publicKeys.get(username);
    }

    public static boolean hasKey(String username) {
        return publicKeys.containsKey(username);
    }

    // ─── Sérialisation clé publique → Base64 (pour colonne DB) ───
    public static String publicKeyToString(PublicKey key) {
        return Base64.getEncoder().encodeToString(key.getEncoded());
    }

    // ─── Désérialisation Base64 → PublicKey ───────────────────────
    public static PublicKey stringToPublicKey(String base64Key) throws Exception {
        byte[] decoded = Base64.getDecoder().decode(base64Key);
        return KeyFactory.getInstance("RSA")
                .generatePublic(new X509EncodedKeySpec(decoded));
    }

    // ─── Sérialisation clé privée → Base64 ───────────────────────
    public static String privateKeyToString(PrivateKey key) {
        return Base64.getEncoder().encodeToString(key.getEncoded());
    }

    // ─── Désérialisation Base64 → PrivateKey ─────────────────────
    public static PrivateKey stringToPrivateKey(String base64Key) throws Exception {
        byte[] decoded = Base64.getDecoder().decode(base64Key);
        return KeyFactory.getInstance("RSA")
                .generatePrivate(new PKCS8EncodedKeySpec(decoded));
    }

    // ─── Chiffrement RSA (ex: clé AES → chiffré avec clé publique) ─
    public static String encryptWithPublicKey(byte[] data, PublicKey publicKey) throws Exception {
        Cipher cipher = Cipher.getInstance("RSA/ECB/OAEPWithSHA-256AndMGF1Padding");
        cipher.init(Cipher.ENCRYPT_MODE, publicKey);
        return Base64.getEncoder().encodeToString(cipher.doFinal(data));
    }

    // ─── Déchiffrement RSA (avec clé privée) ─────────────────────
    public static byte[] decryptWithPrivateKey(String encryptedData, PrivateKey privateKey) throws Exception {
        Cipher cipher = Cipher.getInstance("RSA/ECB/OAEPWithSHA-256AndMGF1Padding");
        cipher.init(Cipher.DECRYPT_MODE, privateKey);
        return cipher.doFinal(Base64.getDecoder().decode(encryptedData));
    }
}