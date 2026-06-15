package serveur.server;

//package network;

import java.net.*;
import java.io.*;

public class ChatClient {

    private Socket socket;
    private BufferedReader in;
    private PrintWriter out;

    public ChatClient(String host, int port) throws Exception {
        socket = new Socket(host, port);
        in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
        out = new PrintWriter(socket.getOutputStream(), true);

        new Thread(() -> listen()).start();
    }

    private void listen() {
        try {
            String msg;
            while ((msg = in.readLine()) != null) {
                System.out.println("Reçu: " + msg);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public void send(String msg) {
        out.println(msg);
    }
}
