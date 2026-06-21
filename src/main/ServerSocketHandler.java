package main;

import serveur.server.ClientHandler;
import serveur.util.LoggerUtil;

import java.io.*;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.ArrayList;
import java.util.List;

public class ServerSocketHandler {

    private ServerSocket serverSocket;
    private List<ClientHandler> clients = new ArrayList<>();

    public ServerSocketHandler(int port) throws Exception {
        serverSocket = new ServerSocket(port);
        LoggerUtil.log("Serveur lancé sur le port " + port);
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
