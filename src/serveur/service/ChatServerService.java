package serveur.service;

import commun.model.ChatServerInfo;
import commun.model.Utilisateur;
import serveur.repository.ChatServerRepository;
import serveur.service.UserService;

import java.util.ArrayList;
import java.util.List;

public class ChatServerService {

    private final ChatServerRepository chatServerRepository = new ChatServerRepository();
    private final UserService userService = new UserService();

    public List<ChatServerInfo> findAll() {
        return chatServerRepository.findAll();
    }

    public List<ChatServerInfo> findAvailableForUser(int userId) {
        return chatServerRepository.findRunningForUser(userId);
    }

    public ChatServerInfo findById(int serverId) {
        return chatServerRepository.findById(serverId);
    }

    public boolean startServer(int serverId) {
        return chatServerRepository.setRunning(serverId, true);
    }

    public boolean stopServer(int serverId) {
        return chatServerRepository.setRunning(serverId, false);
    }

    public boolean userHasAccess(Utilisateur user, int serverId) {
        return user != null && (user.isAdmin() || chatServerRepository.userHasAccess(user.getUserId(), serverId));
    }

    public boolean grantUserAccess(int userId, int serverId) {
        return chatServerRepository.grantUserAccess(userId, serverId);
    }

    public boolean revokeUserAccess(int userId, int serverId) {
        return chatServerRepository.revokeUserAccess(userId, serverId);
    }

    public List<Utilisateur> findMembers(int serverId) {
        List<Utilisateur> members = new ArrayList<>();
        for (Integer userId : chatServerRepository.findMemberIds(serverId)) {
            Utilisateur user = userService.findById(userId);
            if (user != null && user.isActive()) members.add(user);
        }
        return members;
    }

    public int createServer(String name, String description) {
        ChatServerInfo server = new ChatServerInfo(0, name, description,
                "localhost", 5000, false, null, null);
        return chatServerRepository.create(server);
    }

    public boolean updateServer(int serverId, String name, String description) {
        return chatServerRepository.update(serverId, name, description);
    }

    public boolean deleteServer(int serverId) {
        return chatServerRepository.delete(serverId);
    }
}
