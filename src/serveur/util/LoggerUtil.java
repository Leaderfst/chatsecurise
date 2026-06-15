package serveur.util;


import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class LoggerUtil {

    private static final DateTimeFormatter FORMAT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    // 🧾 log simple
    public static void log(String message) {
        System.out.println("[INFO] " + time() + " - " + message);
    }

    // ⚠️ log warning
    public static void warn(String message) {
        System.out.println("[WARN] " + time() + " - " + message);
    }

    // ❌ log erreur
    public static void error(String message) {
        System.err.println("[ERROR] " + time() + " - " + message);
    }

    // 🔐 log sécurité (cybersécurité / SOC)
    public static void security(String message) {
        System.out.println("[SECURITY] " + time() + " - " + message);
    }

    // ⏱️ heure actuelle
    private static String time() {
        return LocalDateTime.now().format(FORMAT);
    }
}
