package tests;

import commun.model.Utilisateur;
import commun.exception.AuthenticationException;
import serveur.service.AuthService;
import serveur.util.LoggerUtil;

/**
 * Test d'authentification.
 * CORRECTIONS :
 *  - Suppression de UserStore → utilisation de AuthService + PostgreSQL
 *  - Inscription avec email (requis par la table UTILISATEUR)
 *  - BCrypt : comparaison hash correcte via AuthService.login()
 */
public class AuthTest {

    public static void main(String[] args) {

        LoggerUtil.log("=== TEST AUTH START ===");

        AuthService authService = new AuthService();

        // ── Test inscription ─────────────────────────────────────
        try {
            boolean registered = authService.register("alice", "alice@test.com", "motdepasse123");
            System.out.println("Register alice     : " + (registered ? "OK" : "déjà existant"));
        } catch (Exception e) {
            LoggerUtil.error("Erreur inscription : " + e.getMessage());
        }

        // ── Test login correct ────────────────────────────────────
        try {
            Utilisateur user = authService.login("alice", "motdepasse123");
            System.out.println("Login correct      : OK  → userId=" + user.getUserId()
                    + ", email=" + user.getEmail());
        } catch (AuthenticationException e) {
            System.out.println("Login correct      : ÉCHEC → " + e.getMessage());
        }

        // ── Test login mot de passe incorrect ─────────────────────
        try {
            authService.login("alice", "mauvaismdp");
            System.out.println("Login incorrect    : ÉCHEC (aurait dû lever une exception)");
        } catch (AuthenticationException e) {
            System.out.println("Login incorrect    : OK  → exception attendue : " + e.getMessage());
        }

        // ── Test utilisateur inexistant ───────────────────────────
        try {
            authService.login("inconnu", "1234");
            System.out.println("User inexistant    : ÉCHEC (aurait dû lever une exception)");
        } catch (AuthenticationException e) {
            System.out.println("User inexistant    : OK  → " + e.getMessage());
        }

        LoggerUtil.log("=== TEST AUTH END ===");
    }
}