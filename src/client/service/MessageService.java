package client.service;

import commun.model.Message;
// import serveur.service.MessageService;
import serveur.util.LoggerUtil;

import javax.crypto.SecretKey;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.util.List;

/**
 * Service de messagerie côté client.
 * CORRECTIONS :
 *  - sender était une String → senderId/receiverId sont des int (FK UTILISATEUR)
 *  - Délègue au serveur.service.MessageService pour la logique métier
 *  - AES sans IV → AES-256-GCM avec nonce (géré dans serveur.service.MessageService)
 */
public class MessageService {

    private final serveur.service.MessageService serverMessageService
            = new serveur.service.MessageService();

    private final SecretKey sessionKey;
    private final PrivateKey privateKey;

    public MessageService(SecretKey sessionKey, PrivateKey privateKey) {
        this.sessionKey = sessionKey;
        this.privateKey = privateKey;
    }

    // ─── Envoyer un message ───────────────────────────────────────
    public Message sendMessage(int senderId, int receiverId, String content) {
        try {
            return serverMessageService.sendMessage(senderId, receiverId,
                    content, sessionKey, privateKey);
        } catch (Exception e) {
            LoggerUtil.error("Erreur envoi message : " + e.getMessage());
            return null;
        }
    }

    // ─── Lire (déchiffrer) un message ────────────────────────────
    public String readMessage(Message msg) {
        try {
            return serverMessageService.readMessage(msg, sessionKey);
        } catch (Exception e) {
            LoggerUtil.error("Erreur lecture message : " + e.getMessage());
            return null;
        }
    }

    // ─── Vérifier la signature d'un message ───────────────────────
    public boolean verifyMessage(Message msg, PublicKey senderPublicKey) {
        try {
            return serverMessageService.verifyMessage(msg, senderPublicKey);
        } catch (Exception e) {
            LoggerUtil.error("Erreur vérification signature : " + e.getMessage());
            return false;
        }
    }

    // ─── Récupérer une conversation ───────────────────────────────
    public List<Message> getConversation(int userId1, int userId2) {
        return serverMessageService.getConversation(userId1, userId2);
    }

    // ─── Messages non lus ────────────────────────────────────────
    public List<Message> getUnreadMessages(int receiverId) {
        return serverMessageService.getUnreadMessages(receiverId);
    }

    public void markAsRead(int messageId) {
        serverMessageService.markAsRead(messageId);
    }
}