package serveur.service;

import commun.model.Utilisateur;
import serveur.repository.UserRepository;
import serveur.util.LoggerUtil;

import java.util.List;

/**
 * Service utilisateur côté serveur.
 * CORRECTIONS :
 *  - Suppression de UserStore (HashMap en mémoire) → UserRepository + PostgreSQL
 *  - Ajout findById, findAllActive, deactivateUser
 */
public class UserService {

    private final UserRepository userRepository = new UserRepository();

    public boolean exists(String username) {
        return userRepository.exists(username);
    }

    public Utilisateur findByUsername(String username) {
        Utilisateur u = userRepository.findByUsername(username);
        if (u != null) u.setOnline(serveur.server.OnlineUsersManager.isOnline(u.getUsername()));
        return u;
    }

    public Utilisateur findById(int userId) {
        Utilisateur u = userRepository.findById(userId);
        if (u != null) u.setOnline(serveur.server.OnlineUsersManager.isOnline(u.getUsername()));
        return u;
    }

    public List<Utilisateur> findAllActive() {
        List<Utilisateur> users = userRepository.findAllActive();
        for (Utilisateur u : users) {
            u.setOnline(serveur.server.OnlineUsersManager.isOnline(u.getUsername()));
        }
        return users;
    }

    public void deactivateUser(int userId) {
        boolean ok = userRepository.deactivateUser(userId);
        if (ok) LoggerUtil.log("Compte désactivé : userId=" + userId);
        else    LoggerUtil.error("Échec désactivation : userId=" + userId);
    }

    public boolean updateCurrentServer(int userId, Integer serverId) {
        return userRepository.updateCurrentServer(userId, serverId);
    }

    public boolean updateProfile(Utilisateur user, String username, String profilePicturePath) {
        if (user == null || username == null || username.trim().isEmpty()) {
            return false;
        }
        String cleanUsername = username.trim();
        if (!userRepository.isUsernameAvailable(cleanUsername, user.getUserId())) {
            return false;
        }
        boolean ok = userRepository.updateProfile(user.getUserId(), cleanUsername, profilePicturePath);
        if (ok) {
            user.setUsername(cleanUsername);
            user.setProfilePicturePath(profilePicturePath);
        }
        return ok;
    }

    public boolean updatePublicKey(int userId, String publicKeyBase64) {
        return userRepository.updatePublicKey(userId, publicKeyBase64);
    }

    public boolean updateKeyMaterial(int userId, String publicKeyBase64,
                                     String encryptedPrivateKey, String privateKeyIvHex) {
        return userRepository.updateKeyMaterial(userId, publicKeyBase64, encryptedPrivateKey, privateKeyIvHex);
    }

    public String[] getPrivateKeyMaterial(int userId) {
        return userRepository.getPrivateKeyMaterial(userId);
    }
}
