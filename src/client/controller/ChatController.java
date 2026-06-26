package client.controller;

import client.service.MessageService;
import commun.model.Message;

import javax.crypto.SecretKey;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.util.List;

/**
 * Contrôleur de chat.
 * CORRECTIONS :
 *  - sender était une String → senderId/receiverId sont des int
 *  - Ajout de privateKey pour signature RSA
 *  - Ajout getConversation, getUnreadMessages, markAsRead, verifyMessage
 */
public class ChatController {

    private final MessageService messageService;

    public ChatController(SecretKey sessionKey, PrivateKey privateKey) {
        this.messageService = new MessageService(sessionKey, privateKey);
    }

    // ─── Envoyer un message ───────────────────────────────────────
    public Message sendMessage(int senderId, int receiverId, String content) {
        try {
            return messageService.sendMessage(senderId, receiverId, content);
        } catch (Exception e) {
            System.out.println("Erreur envoi message : " + e.getMessage());
            return null;
        }
    }

    // ─── Lire (déchiffrer) un message ────────────────────────────
    public String readMessage(Message message) {
        try {
            return messageService.readMessage(message);
        } catch (Exception e) {
            System.out.println("Erreur lecture message : " + e.getMessage());
            return null;
        }
    }

    // ─── Vérifier la signature ────────────────────────────────────
    public boolean verifyMessage(Message message, PublicKey senderPublicKey) {
        return messageService.verifyMessage(message, senderPublicKey);
    }

    // ─── Récupérer une conversation ───────────────────────────────
    public List<Message> getConversation(int userId1, int userId2) {
        return messageService.getConversation(userId1, userId2);
    }

    // ─── Messages non lus ─────────────────────────────────────────
    public List<Message> getUnreadMessages(int receiverId) {
        return messageService.getUnreadMessages(receiverId);
    }

    public void markAsRead(int messageId) {
        messageService.markAsRead(messageId);
    }
}