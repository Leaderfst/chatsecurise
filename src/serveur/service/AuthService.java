package serveur.service;

import commun.model.UserStore;
import serveur.security.PasswordHasher;

public class AuthService {

    // 🔓 connexion
    public static boolean login(String username, String password) {
        if (!UserStore.userExists(username)) return false;
        String storedPassword = UserStore.users.get(username);
        return storedPassword.equals(password);
    }

    // 📝 inscription
    public static boolean register(String username, String password) {
        return UserStore.register(username, password);
    }
}
