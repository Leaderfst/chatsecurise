package serveur.service;


import serveur.security.AESManager;

import javax.crypto.SecretKey;

public class MessageService {

    private SecretKey sessionKey;

    public MessageService(SecretKey key) {
        this.sessionKey = key;
    }

    // 🔐 chiffrer message avant envoi
    public String prepareMessage(String message) {
        try {
            return AESManager.encrypt(message, sessionKey);
        } catch (Exception e) {
            throw new RuntimeException("Erreur chiffrement message");
        }
    }

    // 🔓 déchiffrer message reçu
    public String readMessage(String encryptedMessage) {
        try {
            return AESManager.decrypt(encryptedMessage, sessionKey);
        } catch (Exception e) {
            throw new RuntimeException("Erreur déchiffrement message");
        }
    }
}
