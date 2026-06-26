package serveur.util;

/**
 * Constantes de l'application.
 * CORRECTIONS :
 *  - AES_KEY_SIZE : 128 → 256 bits (conforme au schéma SQL et CDC)
 */
public class Constants {

    // ─── Réseau ───────────────────────────────────────────────────
    public static final int    SERVER_PORT = 5000;
    public static final String SERVER_HOST = "localhost";

    // ─── Cryptographie ────────────────────────────────────────────
    public static final int RSA_KEY_SIZE = 2048;
    public static final int AES_KEY_SIZE = 256;   // AES-256-CBC

    // ─── Sécurité / Authentification ─────────────────────────────
    public static final int MAX_FAILED_ATTEMPTS    = 5;
    public static final int LOCK_DURATION_MINUTES  = 15;
    public static final int SESSION_KEY_HOURS      = 1;

    // ─── Messages système ─────────────────────────────────────────
    public static final String LOGIN_SUCCESS = "Connexion réussie";
    public static final String LOGIN_FAILED  = "Identifiants incorrects";

    // ─── Application ─────────────────────────────────────────────
    public static final String APP_NAME = "ChatSécurisé";
}