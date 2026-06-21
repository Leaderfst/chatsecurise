package client.service;

import commun.model.Utilisateur;
import serveur.repository.UserRepository;

public class UserService {

    private UserRepository userRepository = new UserRepository();

    // 👤 récupérer user
    public Utilisateur getUser(String username) {
        return userRepository.findByUsername(username);
    }

    // 📊 mettre user online
    public void setOnline(String username, boolean status) {
        Utilisateur user = userRepository.findByUsername(username);

        if (user != null) {
            user.setOnline(status);
        }
    }

    // ✏️ update profil
    public void updateProfile(Utilisateur user) {
        userRepository.save(user);
    }

    // ❓ vérifier existence
    public boolean exists(String username) {
        return userRepository.exists(username);
    }
}
