package serveur.dao;

import serveur.util.LoggerUtil;

import java.io.FileInputStream;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

/**
 * Connexion PostgreSQL (Singleton).
 */
public class DatabaseConnection {

    private static Connection connection;
    private static final Properties PROPERTIES = loadProperties();

    private DatabaseConnection() {}

    public static Connection getConnection() {
        try {
            if (connection == null || connection.isClosed()) {
                Class.forName("org.postgresql.Driver");
                connection = DriverManager.getConnection(
                        getConfig("db.url", "DB_URL"),
                        getConfig("db.username", "DB_USERNAME"),
                        getConfig("db.password", "DB_PASSWORD"));
                LoggerUtil.log("Connexion PostgreSQL établie.");
            }
        } catch (ClassNotFoundException e) {
            LoggerUtil.error("Driver PostgreSQL introuvable : " + e.getMessage());
        } catch (SQLException e) {
            LoggerUtil.error("Erreur connexion DB : " + e.getMessage());
        }
        return connection;
    }

    public static String getConfig(String propertyKey, String envKey) {
        String envValue = System.getenv(envKey);
        if (envValue != null && !envValue.isBlank()) {
            return envValue;
        }
        return PROPERTIES.getProperty(propertyKey, "").trim();
    }

    public static int getIntConfig(String propertyKey, String envKey, int defaultValue) {
        String value = getConfig(propertyKey, envKey);
        if (value.isBlank()) return defaultValue;
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException e) {
            LoggerUtil.warn("Configuration numérique invalide pour " + propertyKey + " : " + value);
            return defaultValue;
        }
    }

    private static Properties loadProperties() {
        Properties props = new Properties();
        String[] localPaths = {
                "src/resources/database.properties",
                "src/main/resources/database.properties"
        };
        for (String localPath : localPaths) {
            Path path = Path.of(localPath);
            if (!Files.exists(path)) {
                continue;
            }
            try (InputStream file = new FileInputStream(path.toFile())) {
                props.load(file);
                LoggerUtil.log("Configuration chargee depuis " + localPath);
                return props;
            } catch (Exception e) {
                LoggerUtil.warn("Lecture " + localPath + " impossible : " + e.getMessage());
            }
        }

        try (InputStream classpath = DatabaseConnection.class.getClassLoader()
                .getResourceAsStream("database.properties")) {
            if (classpath != null) {
                props.load(classpath);
                LoggerUtil.log("Configuration chargee depuis le classpath.");
                return props;
            }
        } catch (Exception e) {
            LoggerUtil.warn("Lecture classpath database.properties impossible : " + e.getMessage());
        }

        LoggerUtil.warn("Fichier database.properties introuvable, variables d'environnement attendues.");
        return props;
    }
}
