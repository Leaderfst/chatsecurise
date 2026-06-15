package tests;

import dao.DatabaseConnection;
import repository.UserRepository;
import repository.MessageRepository;
import model.Utilisateur;
import model.Message;
import serveur.dao.DatabaseConnection;
import serveur.util.LoggerUtil;
import util.LoggerUtil;

import java.sql.Connection;

public class DatabaseTest {

    public static void main(String[] args) {

        LoggerUtil LoggerUtil = null;
        LoggerUtil.log("=== TEST DATABASE START ===");

        try {
            // 🔌 test connexion DB
            serveur.dao.DatabaseConnection DatabaseConnection = null;
            Connection conn = DatabaseConnection.getConnection();

            if (conn != null) {
                LoggerUtil.log("Connexion base de données OK");
            } else {
                LoggerUtil.error("Connexion base de données échouée");
                return;
            }

            // 👤 TEST USER REPOSITORY
            tests.UserRepository userRepo = new UserRepository();

            Utilisateur user = new Utilisateur("testUser", "hash123");

            boolean saved = userRepo.save(user);
            System.out.println("User saved: " + saved);

            Utilisateur foundUser = userRepo.findByUsername("testUser");

            if (foundUser != null) {
                System.out.println("User trouvé: " + foundUser.getUsername());
            } else {
                System.out.println("User non trouvé");
            }

            // 💬 TEST MESSAGE REPOSITORY
            MessageRepository msgRepo = new MessageRepository();

            Message msg = new Message("testUser", "Hello DB", false);

            boolean msgSaved = msgRepo.save(msg);
            System.out.println("Message saved: " + msgSaved);

            System.out.println("Messages dans DB:");
            for (Message m : msgRepo.findAll()) {
                System.out.println("- " + m.getSender() + ": " + m.getContent());
            }

            LoggerUtil.log("=== TEST DATABASE END SUCCESS ===");

        } catch (Exception e) {
            LoggerUtil.error("Erreur test DB: " + e.getMessage());
            e.printStackTrace();
        }
    }
}
