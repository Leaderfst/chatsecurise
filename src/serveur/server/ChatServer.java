package serveur.server;

//package network;

import java.net.*;
import java.io.*;
import java.util.*;

public class ChatServer {

    private static List<ClientHandler> clients = new ArrayList<>();

    public static void main(String[] args) throws Exception {
        ServerSocket serverSocket = new ServerSocket(5000);
        System.out.println("Serveur démarré...");

        while (true) {
            Socket socket = serverSocket.accept();
            ClientHandler handler = new ClientHandler(socket, clients);
            clients.add(handler);
            new Thread((Runnable) handler).start();
        }
    }
}
