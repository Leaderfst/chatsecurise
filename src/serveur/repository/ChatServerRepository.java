package serveur.repository;

import commun.model.ChatServerInfo;
import serveur.dao.ChatServerDAO;

import java.util.List;

public class ChatServerRepository {

    private final ChatServerDAO chatServerDAO = new ChatServerDAO();

    public List<ChatServerInfo> findAll() {
        return chatServerDAO.findAll();
    }

    public List<ChatServerInfo> findRunning() {
        return chatServerDAO.findRunning();
    }

    public ChatServerInfo findById(int serverId) {
        return chatServerDAO.findById(serverId);
    }

    public boolean setRunning(int serverId, boolean running) {
        return chatServerDAO.setRunning(serverId, running);
    }
}
