package client.controller;

import service.AuthService;
import model.Utilisateur;
import exception.AuthenticationException;
import util.LoggerUtil;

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
