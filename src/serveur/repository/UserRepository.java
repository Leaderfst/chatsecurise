package serveur.repository;

import commun.model.Utilisateur;
import serveur.dao.UserDAO;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Repository Utilisateur.
 * CORRECTIONS :
 *  - Aligné sur le nouveau UserDAO (PostgreSQL)
 *  - Ajout : findById, findAllActive, existsByEmail,
 *    updateLastLogin, incrementFailedAttempts, lockAccount,
 *    resetFailedAttempts, deactivateUser
 */
public class UserRepository {

    private final UserDAO userDAO = new UserDAO();

    public boolean save(Utilisateur user) {
        return userDAO.saveUser(user);
    }

    public Utilisateur findByUsername(String username) {
        return userDAO.findByUsername(username);
    }

    public Utilisateur findById(int userId) {
        return userDAO.findById(userId);
    }

    public List<Utilisateur> findAllActive() {
        return userDAO.findAllActive();
    }

    public boolean exists(String username) {
        return userDAO.existsByUsername(username);
    }

    public boolean existsByEmail(String email) {
        return userDAO.existsByEmail(email);
    }

    public boolean updateLastLogin(int userId) {
        return userDAO.updateLastLogin(userId);
    }

    public boolean incrementFailedAttempts(int userId) {
        return userDAO.incrementFailedAttempts(userId);
    }

    public boolean resetFailedAttempts(int userId) {
        return userDAO.resetFailedAttempts(userId);
    }

    public boolean lockAccount(int userId, LocalDateTime until) {
        return userDAO.lockAccount(userId, until);
    }

    public boolean deactivateUser(int userId) {
        return userDAO.deactivateUser(userId);
    }

    public boolean updateCurrentServer(int userId, Integer serverId) {
        return userDAO.updateCurrentServer(userId, serverId);
    }

    public boolean updateProfile(int userId, String username, String profilePicturePath) {
        return userDAO.updateProfile(userId, username, profilePicturePath);
    }

    public boolean isUsernameAvailable(String username, int currentUserId) {
        return userDAO.isUsernameAvailable(username, currentUserId);
    }

    public boolean updatePublicKey(int userId, String publicKeyBase64) {
        return userDAO.updatePublicKey(userId, publicKeyBase64);
    }

    public boolean updateKeyMaterial(int userId, String publicKeyBase64,
                                     String encryptedPrivateKey, String privateKeyIvHex) {
        return userDAO.updateKeyMaterial(userId, publicKeyBase64, encryptedPrivateKey, privateKeyIvHex);
    }

    public String[] getPrivateKeyMaterial(int userId) {
        return userDAO.getPrivateKeyMaterial(userId);
    }
}
