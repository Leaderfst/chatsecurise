package serveur.server;

import serveur.util.LoggerUtil;
import serveur.service.ChatServerService;
import serveur.service.UserService;
import commun.model.ChatServerInfo;
import commun.model.Utilisateur;

import java.io.*;
import java.net.Socket;
import java.util.List;

public class ClientHandler implements Runnable {

    private final Socket              socket;
    private final BufferedReader      in;
    private final PrintWriter         out;
    private final List<ClientHandler> clients;
    private final UserService userService = new UserService();
    private final ChatServerService chatServerService = new ChatServerService();
    private String username = null;
    private int userId = 0;
    private boolean admin = false;
    private Integer currentServerId = null;

    public ClientHandler(Socket socket, List<ClientHandler> clients) throws Exception {
        this.socket  = socket;
        this.clients = clients;
        this.in  = new BufferedReader(new InputStreamReader(socket.getInputStream()));
        this.out = new PrintWriter(socket.getOutputStream(), true);
    }

    @Override
    public void run() {
        try {
            String line;
            while ((line = in.readLine()) != null) {

                // Enregistrement : "REGISTER:alice"
                if (line.startsWith("REGISTER:")) {
                    this.username = line.substring(9).trim();
                    Utilisateur user = userService.findByUsername(username);
                    if (user != null) {
                        this.userId = user.getUserId();
                        this.admin = user.isAdmin();
                    }
                    OnlineUsersManager.register(username, this);
                    LoggerUtil.log("Client enregistré : " + username);
                    out.println("OK:Bienvenue " + username + ":" + (admin ? "ADMIN" : "USER"));
                    continue;
                }

                if (line.startsWith("JOIN_SERVER:")) {
                    joinServer(line.substring(12).trim());
                    continue;
                }

                if ("LEAVE_SERVER".equals(line)) {
                    leaveServer();
                    continue;
                }

                if (line.startsWith("SERVER_MESSAGE:")) {
                    sendServerMessage(line.substring(15));
                    continue;
                }

                if (line.startsWith("ADMIN_START:")) {
                    setServerRunning(line.substring(12).trim(), true);
                    continue;
                }

                if (line.startsWith("ADMIN_STOP:")) {
                    setServerRunning(line.substring(11).trim(), false);
                    continue;
                }

                if (line.startsWith("ADMIN_BROADCAST:")) {
                    broadcastAdmin(line.substring(16));
                    continue;
                }

                if (line.startsWith("TO:")) {
                    String[] parts = line.split(":", 4);
                    if (parts.length == 4) {
                        String to      = parts[1];
                        String from    = parts[2];
                        String content = parts[3];
                        OnlineUsersManager.send(to, "FROM:" + from + ":" + content);
                        LoggerUtil.log("Routé : " + from + " → " + to);
                    }
                    continue;
                }
            }
        } catch (Exception e) {
            LoggerUtil.error("ClientHandler [" + username + "] : " + e.getMessage());
        } finally {
            if (username != null) {
                if (userId > 0) userService.updateCurrentServer(userId, null);
                OnlineUsersManager.unregister(username);
                LoggerUtil.log("Client déconnecté : " + username);
            }
            clients.remove(this);
            try { socket.close(); } catch (Exception ignored) {}
        }
    }

    public void deliver(String message) {
        out.println(message);
    }

    public String getUsername() { return username; }
    public Integer getCurrentServerId() { return currentServerId; }

    public void disconnectFromCurrentServer(String notification) {
        if (currentServerId != null && userId > 0) {
            userService.updateCurrentServer(userId, null);
        }
        currentServerId = null;
        if (notification != null && !notification.isBlank()) {
            deliver(notification);
        }
    }

    private void joinServer(String serverIdText) {
        if (username == null) {
            out.println("ERROR:Vous devez etre connecte.");
            return;
        }

        try {
            int serverId = Integer.parseInt(serverIdText);
            ChatServerInfo server = chatServerService.findById(serverId);
            if (server == null) {
                out.println("ERROR:Serveur introuvable.");
                return;
            }
            if (!server.isRunning() && !admin) {
                out.println("ERROR:Serveur arrete.");
                return;
            }
            currentServerId = serverId;
            if (userId > 0) userService.updateCurrentServer(userId, serverId);
            out.println("JOINED:" + serverId + ":" + server.getName());
            for (OnlineUsersManager.ServerMessage message : OnlineUsersManager.getServerHistory(serverId)) {
                out.println("FROM_SERVER:" + serverId + ":" + message.getSender() + ":" + message.getContent());
            }
            LoggerUtil.log(username + " a rejoint " + server.getName());
        } catch (NumberFormatException e) {
            out.println("ERROR:Serveur invalide.");
        }
    }

    private void leaveServer() {
        disconnectFromCurrentServer("LEFT_SERVER");
    }

    private void sendServerMessage(String content) {
        if (currentServerId == null) {
            out.println("ERROR:Selectionnez un serveur.");
            return;
        }
        ChatServerInfo server = chatServerService.findById(currentServerId);
        if (server == null || !server.isRunning()) {
            out.println("ERROR:Serveur indisponible.");
            return;
        }
        OnlineUsersManager.saveServerMessage(currentServerId, username, content);
        OnlineUsersManager.broadcastToServer(
                currentServerId,
                "FROM_SERVER:" + currentServerId + ":" + username + ":" + content,
                username);
        OnlineUsersManager.broadcastAll("SERVER_BADGE:" + currentServerId);
    }

    private void setServerRunning(String serverIdText, boolean running) {
        if (!admin) {
            out.println("ERROR:Action admin requise.");
            return;
        }
        try {
            int serverId = Integer.parseInt(serverIdText);
            boolean ok = running
                    ? chatServerService.startServer(serverId)
                    : chatServerService.stopServer(serverId);
            if (!running && ok) {
                OnlineUsersManager.notifyServerStopped(serverId);
            }
            out.println((ok ? "ADMIN_OK:" : "ERROR:") + (running ? "Serveur demarre." : "Serveur arrete."));
        } catch (NumberFormatException e) {
            out.println("ERROR:Serveur invalide.");
        }
    }

    private void broadcastAdmin(String content) {
        if (!admin) {
            out.println("ERROR:Action admin requise.");
            return;
        }
        OnlineUsersManager.broadcastAll("ADMIN_BROADCAST:" + username + ":" + content);
    }
}
