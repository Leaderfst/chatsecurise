package serveur.repository;

import serveur.dao.MessageDAO;
import commun.model.Message;

import java.util.List;

public class MessageRepository {

    private MessageDAO messageDAO = new MessageDAO();

    // 💾 sauvegarder message
    public boolean save(Message message) {
        return messageDAO.saveMessage(message);
    }

    // 📥 récupérer messages
    public List<Message> findAll() {
        return messageDAO.getAllMessages();
    }
}