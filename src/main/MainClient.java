package main;


import network.ClientSocket;
import serveur.util.LoggerUtil;
import view.LoginFrame;
import util.LoggerUtil;

public class MainClient {

    public static void main(String[] args) {

        LoggerUtil LoggerUtil = null;
        try {
            LoggerUtil.log("Démarrage client...");

            // 👉 lancement interface login
            new LoginFrame().setVisible(true);

        } catch (Exception e) {
            LoggerUtil.error("Erreur client: " + e.getMessage());
        }
    }
}
