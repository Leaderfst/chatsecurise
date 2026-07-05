package client.util;

import commun.model.Utilisateur;

import javax.crypto.SecretKey;
import java.security.PrivateKey;

/**
 * Session utilisateur courante (Singleton).
 * Stocke en mémoire les données de l'utilisateur connecté.
 * AJOUT : stockage de la clé privée RSA et de la clé AES de session.
 */
public class Session {

    private static Session instance;

    private Utilisateur currentUser;
    private SecretKey   sessionKey;
    private PrivateKey  privateKey;

    private Session() {}

    public static Session getInstance() {
        if (instance == null) instance = new Session();
        return instance;
    }

    public void open(Utilisateur user, SecretKey sessionKey, PrivateKey privateKey) {
        this.currentUser = user;
        this.sessionKey  = sessionKey;
        this.privateKey  = privateKey;
    }

    public void close() {
        this.currentUser = null;
        this.sessionKey  = null;
        this.privateKey  = null;
    }

    public Utilisateur getCurrentUser() { return currentUser; }
    public SecretKey   getSessionKey()  { return sessionKey; }
    public PrivateKey  getPrivateKey()  { return privateKey; }
    public boolean     isLoggedIn()     { return currentUser != null; }
}