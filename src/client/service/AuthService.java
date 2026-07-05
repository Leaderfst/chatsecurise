package client.service;

import commun.model.Utilisateur;
import commun.exception.AuthenticationException;
// import serveur.service.AuthService;
import serveur.util.LoggerUtil;

/**
 * Service d'authentification côté client.
 * CORRECTIONS :
 *  - Délègue à serveur.service.AuthService (unique source de vérité)
 *  - Inscription requiert email (conforme au modèle Utilisateur et schéma SQL)
 *  - Suppression de la gestion manuelle des clés RSA ici
 *    (gérée dans serveur.service.AuthService)
 */
public class AuthService {

    private final serveur.service.AuthService serverAuth = new serveur.service.AuthService();

    // ─── Inscription ──────────────────────────────────────────────
    public boolean register(String username, String email, String password) {
        return register(username, email, password, false);
    }

    public boolean register(String username, String email, String password, boolean admin) {
        try {
            return serverAuth.register(username, email, password, admin);
        } catch (Exception e) {
            LoggerUtil.error("Erreur inscription : " + e.getMessage());
            return false;
        }
    }

    // ─── Connexion ────────────────────────────────────────────────
    public Utilisateur login(String username, String password)
            throws AuthenticationException {
        return serverAuth.login(username, password);
    }
}
