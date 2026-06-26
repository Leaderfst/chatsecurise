package serveur.server;

import serveur.util.LoggerUtil;

import java.io.*;
import java.net.Socket;
import java.util.List;

public class ClientHandler implements Runnable {

    private final Socket              socket;
    private final BufferedReader      in;
    private final PrintWriter         out;
    private final List<ClientHandler> clients;
    private String username = null;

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
                    OnlineUsersManager.register(username, this);
                    LoggerUtil.log("Client enregistré : " + username);
                    out.println("OK:Bienvenue " + username);
                    continue;
                }

                // Message ciblé : "TO:bob:alice:Bonjour !"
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
}