package client.controller;
import service.UserService;
import model.Utilisateur;

public class ProfileController {

    private UserService userService = new UserService();

    // 👤 récupérer profil
    public Utilisateur getUser(String username) {
        return userService.getUser(username);
    }

    // ✏️ mettre à jour profil
    public void updateProfile(Utilisateur user) {
        userService.updateProfile(user);
    }

    // 📊 statut online/offline
    public void setOnline(String username, boolean status) {
        userService.setOnline(username, status);
    }
}
