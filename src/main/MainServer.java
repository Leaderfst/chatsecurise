package main;

import java.net.InetAddress;

import serveur.dao.DatabaseConnection;
import serveur.util.LoggerUtil;

public class MainServer {

    public static void main(String[] args) {

        try {
            LoggerUtil.log("Démarrage du serveur...");

            int port = DatabaseConnection.getIntConfig("server.port", "SERVER_PORT", 5000);
            main.ServerSocketHandler server = new ServerSocketHandler(port, DatabaseConnection.getConfig("server.host", "SERVER_HOST"));

            server.start();

        } catch (Exception e) {
            LoggerUtil.error("Erreur serveur: " + e.getMessage());
        }
    }
}
