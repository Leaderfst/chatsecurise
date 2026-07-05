package main;

import serveur.server.ClientHandler;
import serveur.util.LoggerUtil;

import java.io.*;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

public class ServerSocketHandler {

    private ServerSocket serverSocket;
    private final List<ClientHandler> clients = new CopyOnWriteArrayList<>();

    public ServerSocketHandler(int port) throws Exception {
        try {
            this.serverSocket = new ServerSocket(port);
            LoggerUtil.log("Serveur lancé sur le port " + port);
        } catch (Exception e) {
            System.out.println(e);
        }
    }

    public ServerSocketHandler(int port, String address) throws Exception {
        try {
            this.serverSocket = new ServerSocket(port, 50, InetAddress.getByName(address));
            LoggerUtil.log("Serveur lancé sur le port " + port);
        } catch (Exception e) {
            System.out.println(e);
        }
    }

    public void start() {
        LoggerUtil.log("Serveur en attente de connexions...");

        while (true) {
            try {
                Socket socket = serverSocket.accept();

                LoggerUtil.log("Nouveau client connecté");

                ClientHandler clientHandler = new ClientHandler(socket, clients);
                clients.add(clientHandler);

                new Thread(clientHandler).start();

            } catch (Exception e) {
                LoggerUtil.error("Erreur connexion client: " + e.getMessage());
            }
        }
    }
}
