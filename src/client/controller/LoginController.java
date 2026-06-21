package client.controller;

import client.service.AuthService;
import commun.model.Utilisateur;
import commun.exception.AuthenticationException;
import serveur.util.LoggerUtil;

public class LoginController {

    private AuthService authService = new AuthService();

    // 🔓 login utilisateur
    public Utilisateur login(String username, String password) {

        try {
            LoggerUtil.log("Tentative login: " + username);

            Utilisateur user = authService.login(username, password);

            LoggerUtil.log("Login réussi: " + username);

            return user;

        } catch (AuthenticationException e) {
            LoggerUtil.error("Login échoué: " + e.getMessage());
            return null;
        }
    }
}
