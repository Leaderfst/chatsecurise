package client.controller;

import client.service.AuthService;
import serveur.util.LoggerUtil;

/**
 * Contrôleur d'inscription.
 * CORRECTIONS :
 *  - Inscription avec username seulement → username + email + password
 */
public class RegisterController {

    private final AuthService authService = new AuthService();

    public boolean register(String username, String email, String password) {
        return register(username, email, password, false);
    }

    public boolean register(String username, String email, String password, boolean admin) {

        LoggerUtil.log("Inscription : " + username + " / " + email);

        boolean result = authService.register(username, email, password, admin);

        if (result) {
            LoggerUtil.log("Inscription réussie : " + username);
        } else {
            LoggerUtil.warn("Inscription échouée : utilisateur ou email déjà existant.");
        }

        return result;
    }
}
