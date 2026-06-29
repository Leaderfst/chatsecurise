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
        return userRepository.findByUsername(username);
    }

    public Utilisateur findById(int userId) {
        return userRepository.findById(userId);
    }

    public List<Utilisateur> findAllActive() {
        return userRepository.findAllActive();
    }

    public void deactivateUser(int userId) {
        boolean ok = userRepository.deactivateUser(userId);
        if (ok) LoggerUtil.log("Compte désactivé : userId=" + userId);
        else    LoggerUtil.error("Échec désactivation : userId=" + userId);
    }

    public boolean updateCurrentServer(int userId, Integer serverId) {
        return userRepository.updateCurrentServer(userId, serverId);
    }
}
