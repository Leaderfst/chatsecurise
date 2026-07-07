package serveur.service;

import commun.model.Utilisateur;
import commun.exception.AuthenticationException;
import serveur.repository.UserRepository;
import serveur.security.KeyVault;
import serveur.security.PasswordHasher;
import serveur.security.RSAKeyManager;
import serveur.security.SessionKeyDeriver;
import serveur.util.LoggerUtil;

import java.security.KeyPair;
import java.time.LocalDateTime;

/**
 * Service d'authentification côté serveur.
 * CORRECTIONS :
 *  - Suppression de UserStore (HashMap en mémoire) → UserRepository + PostgreSQL
 *  - Hash SHA-256 → BCrypt via PasswordHasher
 *  - Inscription : email obligatoire, génération clé RSA, stockage public_key_rsa
 *  - Login : vérification BCrypt, gestion compte verrouillé,
 *    compteur tentatives échouées, mise à jour last_login
 *  - Constante MAX_ATTEMPTS : verrouillage après 5 tentatives (15 min)
 */
public class AuthService {

    private static final int MAX_FAILED_ATTEMPTS = 5;
    private static final int LOCK_DURATION_MINUTES = 15;

    private final UserRepository userRepository = new UserRepository();

    // ─── Inscription ──────────────────────────────────────────────
    public boolean register(String username, String email, String plainPassword)
            throws Exception {
        return register(username, email, plainPassword, false);
    }

    public boolean register(String username, String email, String plainPassword, boolean admin)
            throws Exception {

        if (userRepository.exists(username)) {
            LoggerUtil.warn("Inscription échouée : username déjà pris → " + username);
            return false;
        }
        if (userRepository.existsByEmail(email)) {
            LoggerUtil.warn("Inscription échouée : email déjà utilisé → " + email);
            return false;
        }

        // Génération paire RSA pour le nouvel utilisateur
        KeyPair keyPair  = RSAKeyManager.generateKeyPair();
        String publicKey = RSAKeyManager.publicKeyToString(keyPair.getPublic());
        // La clé privée n'est stockée que chiffrée par la clé dérivée du mot de passe (KeyVault)

        String passwordHash = PasswordHasher.hash(plainPassword);

        Utilisateur user = new Utilisateur(username, email, passwordHash, publicKey);
        user.setRole(admin ? "ADMIN" : "USER");
        boolean saved = userRepository.save(user);

        if (saved) {
            // Persister la clé privée chiffrée pour que la même paire RSA
            // survive aux connexions suivantes (voir KeyVault).
            Utilisateur savedUser = userRepository.findByUsername(username);
            if (savedUser != null) {
                javax.crypto.SecretKey sessionKey = SessionKeyDeriver.derive(plainPassword, username);
                KeyVault.persist(savedUser, keyPair, sessionKey, new UserService());
            }
            LoggerUtil.log("Inscription réussie : " + username);
        }
        return saved;
    }

    // ─── Connexion ────────────────────────────────────────────────
    public Utilisateur login(String username, String plainPassword)
            throws AuthenticationException {

        Utilisateur user = userRepository.findByUsername(username);

        if (user == null) {
            LoggerUtil.warn("Login échoué : utilisateur inconnu → " + username);
            throw new AuthenticationException("Identifiants incorrects.");
        }

        if (!user.isActive()) {
            throw new AuthenticationException("Compte désactivé.");
        }

        // Vérification verrouillage
        if (user.isLocked()) {
            LoggerUtil.security("Compte verrouillé jusqu'à : " + user.getAccountLockedUntil());
            throw new AuthenticationException("Compte temporairement verrouillé. Réessayez plus tard.");
        }

        // Vérification mot de passe BCrypt
        if (!PasswordHasher.verify(plainPassword, user.getPasswordHash())) {
            userRepository.incrementFailedAttempts(user.getUserId());

            int attempts = user.getFailedLoginAttempts() + 1;
            if (attempts >= MAX_FAILED_ATTEMPTS) {
                LocalDateTime lockUntil = LocalDateTime.now().plusMinutes(LOCK_DURATION_MINUTES);
                userRepository.lockAccount(user.getUserId(), lockUntil);
                LoggerUtil.security("Compte verrouillé (5 tentatives) : " + username);
                throw new AuthenticationException(
                        "Trop de tentatives. Compte verrouillé pour " + LOCK_DURATION_MINUTES + " minutes.");
            }

            LoggerUtil.warn("Mot de passe incorrect (" + attempts + "/5) : " + username);
            throw new AuthenticationException("Identifiants incorrects.");
        }

        // Succès : réinitialiser le compteur et mettre à jour last_login
        userRepository.resetFailedAttempts(user.getUserId());
        userRepository.updateLastLogin(user.getUserId());
        user.setOnline(true);

        LoggerUtil.log("Login réussi : " + username);
        return user;
    }
}
