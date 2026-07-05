package main;


import serveur.util.LoggerUtil;
import client.view.LoginFrame;
import client.styles.Theme;

public class MainClient {

    public static void main(String[] args) {

        try {
            LoggerUtil.log("Démarrage client...");
            Theme.install();

            // 👉 lancement interface login
            new LoginFrame().setVisible(true);

        } catch (Exception e) {
            LoggerUtil.error("Erreur client: " + e.getMessage());
        }
    }
}
