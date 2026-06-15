package client.network;

import java.io.*;
import java.net.Socket;

public class ClientSocket {

    private Socket socket;
    private BufferedReader in;
    private PrintWriter out;

    public ClientSocket(String host, int port) {
        try {
            this.socket = new Socket(host, port);

            this.in = new BufferedReader(
                    new InputStreamReader(socket.getInputStream())
            );

            this.out = new PrintWriter(socket.getOutputStream(), true);

            System.out.println("Connecté au serveur !");
        } catch (Exception e) {
            System.out.println("Erreur connexion: " + e.getMessage());
        }
    }

    // 📤 envoyer message
    public void send(String message) {
        out.println(message);
    }

    // 📥 recevoir message
    public String receive() {
        try {
            return in.readLine();
        } catch (Exception e) {
            return null;
        }
    }

    public Socket getSocket() {
        return socket;
    }
}
