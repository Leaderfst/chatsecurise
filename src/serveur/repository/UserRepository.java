package serveur.repository;


import serveur.dao.UserDAO;
import commun.model.Utilisateur;

public class UserRepository {

    private UserDAO userDAO = new UserDAO();

    // 💾 sauvegarder utilisateur
    public boolean save(Utilisateur user) {
        return userDAO.saveUser(user);
    }

    // 🔍 trouver utilisateur
    public Utilisateur findByUsername(String username) {
        return userDAO.findByUsername(username);
    }

    // ❌ vérifier existence
    public boolean exists(String username) {
        return userDAO.findByUsername(username) != null;
    }
}
