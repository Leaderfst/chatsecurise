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

    public List<ChatServerInfo> findRunningForUser(int userId) {
        return chatServerDAO.findRunningForUser(userId);
    }

    public ChatServerInfo findById(int serverId) {
        return chatServerDAO.findById(serverId);
    }

    public boolean setRunning(int serverId, boolean running) {
        return chatServerDAO.setRunning(serverId, running);
    }

    public boolean userHasAccess(int userId, int serverId) {
        return chatServerDAO.userHasAccess(userId, serverId);
    }

    public boolean grantUserAccess(int userId, int serverId) {
        return chatServerDAO.grantUserAccess(userId, serverId);
    }

    public boolean revokeUserAccess(int userId, int serverId) {
        return chatServerDAO.revokeUserAccess(userId, serverId);
    }

    public List<Integer> findMemberIds(int serverId) {
        return chatServerDAO.findMemberIds(serverId);
    }

    public int create(ChatServerInfo server) {
        return chatServerDAO.create(server);
    }

    public boolean update(int serverId, String name, String description) {
        return chatServerDAO.update(serverId, name, description);
    }

    public boolean delete(int serverId) {
        return chatServerDAO.delete(serverId);
    }
}
