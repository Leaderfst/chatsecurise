package client.service;

import model.Utilisateur;
import repository.UserRepository;
import crypto.SignatureUtil;
import exception.AuthenticationException;

import java.security.KeyPair;

public class AuthService {

    private UserRepository userRepository = new UserRepository();

    // 🔐 inscription
    public boolean register(String username, String passwordHash) {

        if (userRepository.exists(username)) {
            return false;
        }

        Utilisateur user = new Utilisateur(username, passwordHash);
        return userRepository.save(user);
    }

    // 🔓 login
    public Utilisateur login(String username, String passwordHash)
            throws AuthenticationException {

        Utilisateur user = userRepository.findByUsername(username);

        if (user == null) {
            throw new AuthenticationException("Utilisateur introuvable");
        }

        if (!user.getPasswordHash().equals(passwordHash)) {
            throw new AuthenticationException("Mot de passe incorrect");
        }

        user.setOnline(true);
        return user;
    }

    // 🔑 générer clé utilisateur (option crypto avancée)
    public KeyPair generateUserKeys() throws Exception {
        return crypto.RSAUtil.generateKeyPair();
    }
}