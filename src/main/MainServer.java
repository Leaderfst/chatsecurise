package main;

import network.ServerSocketHandler;
import serveur.util.LoggerUtil;
import util.Constants;
import util.LoggerUtil;

public class MainServer {

    public static void main(String[] args) {

        LoggerUtil LoggerUtil;
        try {
            LoggerUtil.log("Démarrage du serveur...");

            main.ServerSocketHandler server = new ServerSocketHandler(Constants.SERVER_PORT);

            server.start();

        } catch (Exception e) {
            LoggerUtil.error("Erreur serveur: " + e.getMessage());
        }
    }
}
