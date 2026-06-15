package client.controller;

import service.MessageService;
import model.Message;
import crypto.AESUtil;

import javax.crypto.SecretKey;

public class ChatController {

    private final MessageService messageService;

    public ChatController(SecretKey sessionKey) {
        this.messageService = new MessageService(sessionKey);
    }

    // 📤 envoyer message
    public client.controller.Message sendMessage(String sender, String content) {

        try {
            return messageService.sendMessage(sender, content);

        } catch (Exception e) {
            System.out.println("Erreur envoi message: " + e.getMessage());
            return null;
        }
    }

    // 📥 lire message
    public String readMessage(Message message) {

        try {
            return messageService.readMessage(message);

        } catch (Exception e) {
            System.out.println("Erreur lecture message");
            return null;
        }
    }
}
