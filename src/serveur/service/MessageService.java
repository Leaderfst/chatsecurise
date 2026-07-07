package serveur.service;

import commun.model.Message;
import serveur.repository.MessageRepository;
import serveur.security.AESManager;
import serveur.security.RSAKeyManager;
import serveur.util.LoggerUtil;

import javax.crypto.SecretKey;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.util.Base64;
import java.util.List;

/**
 * Service de messagerie côté serveur.
 * CORRECTIONS :
 *  - senderId/receiverId : String → int (FK vers UTILISATEUR)
 *  - AES sans IV → AES-256-GCM avec nonce aléatoire (stocké dans MESSAGE.iv)
 *  - Signature RSA intégrée (stockée dans MESSAGE.signature)
 *  - Ajout getConversation, getUnreadMessages, markAsRead, deleteMessage
 */
public class MessageService {

    private final MessageRepository messageRepository = new MessageRepository();

    // ─── Préparer et sauvegarder un message chiffré ────────────────
    public Message sendMessage(int senderId, int receiverId,
                               String plainContent, SecretKey aesKey,
                               PrivateKey senderPrivateKey) throws Exception {

        // 1. Générer un nonce aléatoire
        byte[] ivBytes = AESManager.generateIv();
        String ivHex   = AESManager.ivToHex(ivBytes);

        // 2. Chiffrement AES-256-GCM (authentifié)
        String encryptedContent = AESManager.encrypt(plainContent, aesKey, ivBytes);

        // 3. Signature RSA-SHA256 sur le contenu chiffré
        byte[] signatureBytes = sign(encryptedContent, senderPrivateKey);
        String signature      = Base64.getEncoder().encodeToString(signatureBytes);

        // 4. Construire et sauvegarder le message
        Message msg = new Message(senderId, receiverId, encryptedContent, ivHex, signature);
        boolean saved = messageRepository.save(msg);

        if (saved) {
            LoggerUtil.log("Message sauvegardé : " + senderId + " → " + receiverId);
        } else {
            LoggerUtil.error("Échec sauvegarde message : " + senderId + " → " + receiverId);
        }

        return msg;
    }

    // ─── Déchiffrer un message reçu ───────────────────────────────
    public String readMessage(Message msg, SecretKey aesKey) throws Exception {
        byte[] ivBytes = AESManager.hexToIv(msg.getIv());
        return AESManager.decrypt(msg.getEncryptedContent(), aesKey, ivBytes);
    }

    // ─── Vérifier la signature d'un message ───────────────────────
    public boolean verifyMessage(Message msg, PublicKey senderPublicKey) throws Exception {
        byte[] signatureBytes = Base64.getDecoder().decode(msg.getSignature());
        return verify(msg.getEncryptedContent(), signatureBytes, senderPublicKey);
    }

    // ─── Récupérer une conversation entre deux utilisateurs ───────
    public List<Message> getConversation(int userId1, int userId2) {
        return messageRepository.getConversation(userId1, userId2);
    }

    // ─── Messages non lus pour un utilisateur ────────────────────
    public List<Message> getUnreadMessages(int receiverId) {
        return messageRepository.getUnreadMessages(receiverId);
    }

    // ─── Marquer un message comme lu ─────────────────────────────
    public void markAsRead(int messageId) {
        messageRepository.markAsRead(messageId);
    }

    // ─── Suppression logique ──────────────────────────────────────
    public void deleteForSender(int messageId) {
        messageRepository.deleteForSender(messageId);
    }

    public void deleteForReceiver(int messageId) {
        messageRepository.deleteForReceiver(messageId);
    }

    // ─── Signature RSA interne ────────────────────────────────────
    private byte[] sign(String data, PrivateKey privateKey) throws Exception {
        java.security.Signature sig = java.security.Signature.getInstance("SHA256withRSA");
        sig.initSign(privateKey);
        sig.update(data.getBytes("UTF-8"));
        return sig.sign();
    }

    private boolean verify(String data, byte[] signatureBytes, PublicKey publicKey) throws Exception {
        java.security.Signature sig = java.security.Signature.getInstance("SHA256withRSA");
        sig.initVerify(publicKey);
        sig.update(data.getBytes("UTF-8"));
        return sig.verify(signatureBytes);
    }
}