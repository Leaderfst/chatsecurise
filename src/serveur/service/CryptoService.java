package serveur.service;

import serveur.security.AESManager;
import serveur.security.RSAKeyManager;

import javax.crypto.SecretKey;
import java.security.PublicKey;

public class CryptoService {

    private final SecretKey aesKey;

    public CryptoService() throws Exception {
        this.aesKey = AESManager.generateKey();
    }

    public SecretKey getSessionKey() {
        return aesKey;
    }

    // Retourne "ivHex:encryptedBase64"
    public String encryptMessage(String msg) {
        try {
            byte[] iv = AESManager.generateIv();
            String encrypted = AESManager.encrypt(msg, aesKey, iv);
            return AESManager.ivToHex(iv) + ":" + encrypted;
        } catch (Exception e) {
            throw new RuntimeException("Erreur chiffrement", e);
        }
    }

    // Attend le format "ivHex:encryptedBase64"
    public String decryptMessage(String ivAndCipher) {
        try {
            String[] parts = ivAndCipher.split(":", 2);
            byte[] iv = AESManager.hexToIv(parts[0]);
            return AESManager.decrypt(parts[1], aesKey, iv);
        } catch (Exception e) {
            throw new RuntimeException("Erreur déchiffrement", e);
        }
    }

    public PublicKey getUserPublicKey(String username) {
        return RSAKeyManager.getPublicKey(username);
    }
}