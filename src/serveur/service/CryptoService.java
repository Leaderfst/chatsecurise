package serveur.service;

import serveur.security.AESManager;
import serveur.security.RSAKeyManager;

import javax.crypto.SecretKey;
import java.security.PublicKey;

public class CryptoService {

    private SecretKey aesKey;

    // 🔐 générer session sécurisée
    public CryptoService() throws Exception {
        this.aesKey = AESManager.generateKey();
    }

    // 🔑 récupérer clé AES
    public SecretKey getSessionKey() {
        return aesKey;
    }

    // 🔐 chiffrer message
    public String encryptMessage(String msg) {
        try {
            return AESManager.encrypt(msg, aesKey);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    // 🔓 déchiffrer message
    public String decryptMessage(String msg) {
        try {
            return AESManager.decrypt(msg, aesKey);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    // 🔑 obtenir clé publique d’un user (RSA)
    public PublicKey getUserPublicKey(String username) {
        return RSAKeyManager.getPublicKey(username);
    }
}
