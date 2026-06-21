package client.service;

import commun.model.Message;
import serveur.repository.MessageRepository;
import client.crypto.AESUtil;
import client.crypto.SignatureUtil;

import javax.crypto.SecretKey;
import java.security.PrivateKey;
import java.security.PublicKey;

public class MessageService {

    private MessageRepository messageRepository = new MessageRepository();
    private SecretKey sessionKey;

    public MessageService(SecretKey sessionKey) {
        this.sessionKey = sessionKey;
    }

    // 📤 envoyer message sécurisé
    public Message sendMessage(String sender, String content) throws Exception {

        // 🔐 chiffrement AES
        String encrypted = AESUtil.encrypt(content, sessionKey);

        Message msg = new Message(sender, encrypted, true);

        messageRepository.save(msg);

        return msg;
    }

    // 📥 lire message
    public String readMessage(Message msg) throws Exception {
        return AESUtil.decrypt(msg.getContent(), sessionKey);
    }

    // ✍️ signer message (option sécurité avancée)
    public byte[] signMessage(String content, PrivateKey key) throws Exception {
        return SignatureUtil.sign(content, key);
    }

    // 🔍 vérifier signature
    public boolean verifyMessage(String content, byte[] signature, PublicKey key)
            throws Exception {
        return SignatureUtil.verify(content, signature, key);
    }
}
