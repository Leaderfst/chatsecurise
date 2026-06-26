package serveur.server;

import java.util.concurrent.ConcurrentHashMap;

/**
 * Gestionnaire des clients connectés en temps réel.
 * AJOUT : Registry username → ClientHandler pour routing ciblé.
 */
public class OnlineUsersManager {

    private static final ConcurrentHashMap<String, ClientHandler> online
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

    public static void send(String username, String message) {
        ClientHandler handler = online.get(username);
        if (handler != null) {
            handler.deliver(message);
        }
    }
}