package client.controller;

import commun.model.Utilisateur;
import serveur.repository.UserRepository;
import serveur.service.UserService;

/**
 * Contrôleur de profil.
 * CORRECTIONS :
 *  - Suppression de UserService.getProfile(String) / updateProfile(String, String)
 *    qui travaillaient avec UserStore (HashMap)
 *  - Utilisation de UserService → UserRepository → PostgreSQL
 */
public class ProfileController {

    private final UserService userService = new UserService();

    // ─── Récupérer profil par username ────────────────────────────
    public Utilisateur getUser(String username) {
        return userService.findByUsername(username);
    }

    // ─── Récupérer profil par ID ──────────────────────────────────
    public Utilisateur getUserById(int userId) {
        return userService.findById(userId);
    }

    // ─── Statut online/offline (en mémoire uniquement) ───────────
    public void setOnline(String username, boolean status) {
        Utilisateur user = userService.findByUsername(username);
        if (user != null) {
            user.setOnline(status);
        }
    }

    public boolean updateProfile(Utilisateur user, String username, String profilePicturePath) {
        return userService.updateProfile(user, username, profilePicturePath);
    }
}
