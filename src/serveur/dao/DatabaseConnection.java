package serveur.dao;

import serveur.util.LoggerUtil;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/**
 * Connexion PostgreSQL (Singleton).
 * CORRECTIONS :
 *  - Passage de MySQL (jdbc:mysql) vers PostgreSQL (jdbc:postgresql)
 *  - Nom de base : chatdb → chatsecurise (correspond au SQL fourni)
 *  - Gestion reconnexion si connexion coupée
 *  - Chargement explicite du driver PostgreSQL
 */
public class DatabaseConnection {

    private static Connection connection;

    // ⚙️ Adapter ces valeurs à votre environnement
    private static final String URL      = "jdbc:postgresql://localhost:5432/chat_secure";
    private static final String USER     = "postgres";
    private static final String PASSWORD = "layediop@5432";

    private DatabaseConnection() {}

    public static Connection getConnection() {
        try {
            if (connection == null || connection.isClosed()) {
                Class.forName("org.postgresql.Driver");
                connection = DriverManager.getConnection(URL, USER, PASSWORD);
                LoggerUtil.log("Connexion PostgreSQL établie.");
            }
        } catch (ClassNotFoundException e) {
            LoggerUtil.error("Driver PostgreSQL introuvable : " + e.getMessage());
        } catch (SQLException e) {
            LoggerUtil.error("Erreur connexion DB : " + e.getMessage());
        }
        return connection;
    }
}