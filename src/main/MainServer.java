package main;

import serveur.util.LoggerUtil;
import serveur.util.Constants;

public class MainServer {

    public static void main(String[] args) {

        try {
            LoggerUtil.log("Démarrage du serveur...");

            main.ServerSocketHandler server = new ServerSocketHandler(Constants.SERVER_PORT);

            server.start();

        } catch (Exception e) {
            LoggerUtil.error("Erreur serveur: " + e.getMessage());
        }
    }
}
