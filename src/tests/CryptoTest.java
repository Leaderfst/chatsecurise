package tests;

import client.crypto.AESUtil;
import serveur.security.RSAKeyManager;
import serveur.util.LoggerUtil;

import javax.crypto.SecretKey;
import java.security.KeyPair;
// import java.security.PrivateKey;
import java.security.PublicKey;
import java.util.Base64;

/**
 * Test de cryptographie.
 * CORRECTIONS :
 *  - AESUtil.encrypt/decrypt nécessitent maintenant un nonce (AES-256-GCM)
 *  - Test complet : chiffrement + déchiffrement + signature + vérification
 *  - Test chiffrement RSA d'une clé AES (simulation SESSION_KEY)
 */
public class CryptoTest {

    public static void main(String[] args) {

        LoggerUtil.security("=== TEST CRYPTO START ===");

        // ── Test AES-256-GCM ──────────────────────────────────────
        try {
            SecretKey aesKey = AESUtil.generateKey();
            byte[]    iv     = AESUtil.generateIv();

            String original  = "Message secret de test";
            String encrypted = AESUtil.encrypt(original, aesKey, iv);
            String decrypted = AESUtil.decrypt(encrypted, aesKey, iv);

            System.out.println("AES original  : " + original);
            System.out.println("AES chiffré   : " + encrypted);
            System.out.println("AES déchiffré : " + decrypted);
            System.out.println("AES OK        : " + original.equals(decrypted));

            // IV stocké en hex (comme dans la colonne MESSAGE.iv)
            String ivHex      = AESUtil.ivToHex(iv);
            byte[] ivRestored = AESUtil.hexToIv(ivHex);
            String decrypted2 = AESUtil.decrypt(encrypted, aesKey, ivRestored);
            System.out.println("IV hex round-trip : " + original.equals(decrypted2));

        } catch (Exception e) {
            LoggerUtil.error("Erreur test AES : " + e.getMessage());
        }

        // ── Test RSA : stockage clé publique ─────────────────────
        try {
            KeyPair pair = RSAKeyManager.generateKeyPair();
            RSAKeyManager.addPublicKey("bob", pair.getPublic());
            System.out.println("RSA clé stockée   : " + RSAKeyManager.hasKey("bob"));

            // Sérialisation Base64 (comme dans la colonne UTILISATEUR.public_key_rsa)
            String pubBase64  = RSAKeyManager.publicKeyToString(pair.getPublic());
            PublicKey restored = RSAKeyManager.stringToPublicKey(pubBase64);
            System.out.println("RSA sérialisation : " + (restored != null));

        } catch (Exception e) {
            LoggerUtil.error("Erreur test RSA clés : " + e.getMessage());
        }

        // ── Test RSA : chiffrement clé AES (simulation SESSION_KEY)
        try {
            KeyPair   pair   = RSAKeyManager.generateKeyPair();
            SecretKey aesKey = AESUtil.generateKey();

            // Alice chiffre la clé AES avec la clé publique de Bob
            String encryptedKey = RSAKeyManager.encryptWithPublicKey(
                    aesKey.getEncoded(), pair.getPublic());

            // Bob déchiffre avec sa clé privée
            byte[]    decryptedBytes = RSAKeyManager.decryptWithPrivateKey(
                    encryptedKey, pair.getPrivate());
            SecretKey restoredKey    = AESUtil.stringToKey(
                    Base64.getEncoder().encodeToString(decryptedBytes));

            System.out.println("RSA wrap AES key  : " +
                    AESUtil.keyToString(aesKey).equals(AESUtil.keyToString(restoredKey)));

        } catch (Exception e) {
            LoggerUtil.error("Erreur test RSA chiffrement : " + e.getMessage());
        }

        // ── Test Signature RSA-SHA256 ─────────────────────────────
        try {
            KeyPair pair    = RSAKeyManager.generateKeyPair();
            String  message = "Contenu à signer";

            // Signer
            java.security.Signature signer = java.security.Signature.getInstance("SHA256withRSA");
            signer.initSign(pair.getPrivate());
            signer.update(message.getBytes("UTF-8"));
            byte[] sigBytes = signer.sign();

            // Vérifier
            java.security.Signature verifier = java.security.Signature.getInstance("SHA256withRSA");
            verifier.initVerify(pair.getPublic());
            verifier.update(message.getBytes("UTF-8"));
            boolean valid = verifier.verify(sigBytes);

            System.out.println("RSA signature     : " + valid);

        } catch (Exception e) {
            LoggerUtil.error("Erreur test signature : " + e.getMessage());
        }

        LoggerUtil.security("=== TEST CRYPTO END ===");
    }
}