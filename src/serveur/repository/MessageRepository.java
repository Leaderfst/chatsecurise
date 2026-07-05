package serveur.repository;

import commun.model.Message;
import serveur.dao.MessageDAO;

import java.util.List;

/**
 * Repository Message.
 * CORRECTIONS :
 *  - Aligné sur le nouveau MessageDAO (PostgreSQL)
 *  - findAll() supprimé (non pertinent sans filtre utilisateur)
 *  - Ajout : getConversation, getUnreadMessages, markAsRead,
 *    deleteForSender, deleteForReceiver
 */
public class MessageRepository {

    private final MessageDAO messageDAO = new MessageDAO();

    public boolean save(Message message) {
        return messageDAO.saveMessage(message);
    }

    public List<Message> getConversation(int userId1, int userId2) {
        return messageDAO.getConversation(userId1, userId2);
    }

    public List<Message> getUnreadMessages(int receiverId) {
        return messageDAO.getUnreadMessages(receiverId);
    }

    public boolean markAsRead(int messageId) {
        return messageDAO.markAsRead(messageId);
    }

    public boolean deleteForSender(int messageId) {
        return messageDAO.deleteForSender(messageId);
    }

    public boolean deleteForReceiver(int messageId) {
        return messageDAO.deleteForReceiver(messageId);
    }
}