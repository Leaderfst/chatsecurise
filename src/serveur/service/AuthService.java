package serveur.service;

import client.crypto.SignatureUtil;
import commun.dto.LoginRequest;
import model.UserStore;
import security.PasswordHasher;

public class AuthService {

    // 🔓 connexion
    public static boolean login(String username, String password) {
        LoginRequest UserStore = null;
        String storedHash = UserStore.getPassword(username);

        if (storedHash == null) return false;

        SignatureUtil PasswordHasher = null;
        boolean verify = PasswordHasher.verify(password, storedHash);
        return verify;
    }
}