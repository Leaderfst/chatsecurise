package serveur.service;

import commun.model.ChatServerInfo;
import serveur.repository.ChatServerRepository;

import java.util.List;

public class ChatServerService {

    private final ChatServerRepository chatServerRepository = new ChatServerRepository();

    public List<ChatServerInfo> findAll() {
        return chatServerRepository.findAll();
    }

    public List<ChatServerInfo> findAvailableForUser() {
        return chatServerRepository.findRunning();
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
}
