package client.controller;

import client.service.AuthService;
import commun.model.Utilisateur;
import commun.exception.AuthenticationException;
import serveur.util.LoggerUtil;

/**
 * Contrôleur de connexion.
 * CORRECTIONS :
 *  - Délègue à AuthService qui utilise PostgreSQL et BCrypt
 *  - Retourne un Utilisateur complet (userId, email, publicKeyRsa, etc.)
 */
public class LoginController {

    private final AuthService authService = new AuthService();

    public Utilisateur login(String username, String password) {
        try {
            LoggerUtil.log("Tentative login : " + username);
            Utilisateur user = authService.login(username, password);
            LoggerUtil.log("Login réussi : " + username);
            return user;
        } catch (AuthenticationException e) {
            LoggerUtil.error("Login échoué : " + e.getMessage());
            return null;
        }
    }
}