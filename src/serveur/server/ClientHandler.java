package serveur.server;

import java.net.Socket;
import java.util.List;
//package network;

import java.io.*;
import java.net.*;
import java.util.*;

public class ClientHandler implements Runnable {

    private Socket socket;
    private BufferedReader in;
    private PrintWriter out;
    private List<ClientHandler> clients;

    public ClientHandler(Socket socket, List<ClientHandler> clients) throws Exception {
        this.socket = socket;
        this.clients = clients;

        in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
        out = new PrintWriter(socket.getOutputStream(), true);
    }

    @Override
    public void run() {
        try {
            String msg;

            while ((msg = in.readLine()) != null) {
                broadcast(msg);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void broadcast(String msg) {
        for (ClientHandler client : clients) {
            client.out.println(msg);
        }
    }
}
