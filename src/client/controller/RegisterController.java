package client.controller;

import service.AuthService;
import util.LoggerUtil;

public class RegisterController {

    private AuthService authService = new AuthService();

    // 👤 inscription utilisateur
    public boolean register(String username, String password) {

        LoggerUtil.log("Inscription: " + username);

        boolean result = authService.register(username, password);

        if (result) {
            LoggerUtil.log("Inscription réussie");
        } else {
            LoggerUtil.warn("Utilisateur déjà existant");
        }

        return result;
    }
}
