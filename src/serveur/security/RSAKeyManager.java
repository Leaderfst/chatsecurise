package serveur.security;


import java.security.*;
import java.util.HashMap;

public class RSAKeyManager {

    // username -> clé publique
    private static HashMap<String, PublicKey> publicKeys = new HashMap<>();

    // 🔐 générer paire de clés RSA
    public static KeyPair generateKeyPair() throws Exception {
        KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
        generator.initialize(2048);
        return generator.generateKeyPair();
    }

    // ➕ ajouter clé publique utilisateur
    public static void addPublicKey(String username, PublicKey key) {
        publicKeys.put(username, key);
    }

    // 🔍 récupérer clé publique
    public static PublicKey getPublicKey(String username) {
        return publicKeys.get(username);
    }

    // ❓ vérifier existence
    public static boolean hasKey(String username) {
        return publicKeys.containsKey(username);
    }
}
