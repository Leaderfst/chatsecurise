package client.network;

import serveur.util.LoggerUtil;

import java.io.*;
import java.net.Socket;

/**
 * Socket client avec identification username.
 * CORRECTIONS :
 *  - register(username) envoie "REGISTER:username" au serveur à la connexion
 *  - sendTo(to, from, content) envoie "TO:destinataire:expediteur:contenu"
 *  - receive() retourne les lignes brutes pour le thread Receiver
 */
public class ClientSocket {

    private Socket         socket;
    private BufferedReader in;
    private PrintWriter    out;
    private boolean        connected = false;

    public ClientSocket(String host, int port) {
        try {
            this.socket = new Socket(host, port);
            this.in  = new BufferedReader(new InputStreamReader(socket.getInputStream()));
            this.out = new PrintWriter(socket.getOutputStream(), true);
            this.connected = true;
            LoggerUtil.log("Connecté au serveur " + host + ":" + port);
        } catch (Exception e) {
            LoggerUtil.error("Connexion serveur impossible vers " + host + ":" + port
                    + " : " + e.getMessage());
        }
    }

    // Enregistrer le username auprès du serveur
    public void register(String username) {
        send("REGISTER:" + username);
    }

    // Envoyer un message ciblé à un destinataire
    public void sendTo(String to, String from, String content) {
        send("TO:" + to + ":" + from + ":" + content);
    }

    public void joinServer(int serverId) {
        send("JOIN_SERVER:" + serverId);
    }

    public void leaveServer() {
        send("LEAVE_SERVER");
    }

    public void sendServerMessage(String content) {
        send("SERVER_MESSAGE:" + content);
    }

    public void adminStartServer(int serverId) {
        send("ADMIN_START:" + serverId);
    }

    public void adminStopServer(int serverId) {
        send("ADMIN_STOP:" + serverId);
    }

    public void adminBroadcast(String content) {
        send("ADMIN_BROADCAST:" + content);
    }

    // Envoi brut
    public void send(String message) {
        if (connected && out != null) out.println(message);
    }

    // Réception bloquante (à appeler depuis un thread dédié)
    public String receive() {
        try {
            return in.readLine();
        } catch (Exception e) {
            connected = false;
            return null;
        }
    }

    public boolean isConnected() { return connected; }
    public Socket  getSocket()   { return socket; }

    public void close() {
        connected = false;
        try {
            if (socket != null) socket.close();
        } catch (Exception ignored) {
        }
    }
}
