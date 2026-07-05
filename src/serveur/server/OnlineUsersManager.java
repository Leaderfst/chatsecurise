package serveur.server;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Predicate;

/**
 * Gestionnaire des clients connectés en temps réel.
 */
public class OnlineUsersManager {

    private static final ConcurrentHashMap<String, ClientHandler> online
            = new ConcurrentHashMap<>();
    private static final ConcurrentHashMap<Integer, List<ServerMessage>> serverHistory
            = new ConcurrentHashMap<>();

    public static void register(String username, ClientHandler handler) {
        online.put(username, handler);
    }

    public static void unregister(String username) {
        online.remove(username);
    }

    public static boolean isOnline(String username) {
        return online.containsKey(username);
    }

    public static ClientHandler getHandler(String username) {
        return online.get(username);
    }

    public static void send(String username, String message) {
        ClientHandler handler = online.get(username);
        if (handler != null) {
            handler.deliver(message);
        }
    }

    public static void broadcastToServer(int serverId, String message, String excludedUsername) {
        broadcast(handler -> handler.getCurrentServerId() != null
                && handler.getCurrentServerId() == serverId
                && (excludedUsername == null || !excludedUsername.equals(handler.getUsername())), message);
    }

    public static void saveServerMessage(int serverId, String sender, String content) {
        serverHistory
                .computeIfAbsent(serverId, id -> Collections.synchronizedList(new ArrayList<>()))
                .add(new ServerMessage(sender, content));
    }

    public static List<ServerMessage> getServerHistory(int serverId) {
        List<ServerMessage> history = serverHistory.get(serverId);
        if (history == null) {
            return List.of();
        }
        synchronized (history) {
            return new ArrayList<>(history);
        }
    }

    public static void broadcastAll(String message) {
        broadcast(handler -> true, message);
    }

    /** Ensemble des utilisateurs actuellement connectes (temps reel). */
    public static java.util.Set<String> getOnlineUsernames() {
        return new java.util.HashSet<>(online.keySet());
    }

    /** Notifie tous les clients de la liste des utilisateurs en ligne. */
    public static void broadcastPresence() {
        broadcastAll("ONLINE_USERS:" + String.join(",", online.keySet()));
    }

    public static void notifyServerStopped(int serverId) {
        online.values().stream()
                .filter(handler -> handler.getCurrentServerId() != null
                        && handler.getCurrentServerId() == serverId)
                .forEach(handler -> handler.disconnectFromCurrentServer("SERVER_STOPPED:" + serverId));
    }

    private static void broadcast(Predicate<ClientHandler> predicate, String message) {
        online.values().stream()
                .filter(predicate)
                .forEach(handler -> handler.deliver(message));
    }

    public static class ServerMessage {
        private final String sender;
        private final String content;

        public ServerMessage(String sender, String content) {
            this.sender = sender;
            this.content = content;
        }

        public String getSender() { return sender; }
        public String getContent() { return content; }
    }
}
