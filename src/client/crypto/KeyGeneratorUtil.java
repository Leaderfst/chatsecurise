package client.crypto;

import java.security.KeyPair;
import java.security.PublicKey;
import java.util.HashMap;

public class KeyGeneratorUtil {

    // username → clé publique
    private static HashMap<String, PublicKey> publicKeys = new HashMap<>();

    // 🔑 générer clé RSA
    public static KeyPair generateRSAKeyPair() throws Exception {
        return RSAUtil.generateKeyPair();
    }

    // ➕ ajouter clé publique
    public static void addPublicKey(String user, PublicKey key) {
        publicKeys.put(user, key);
    }

    // 🔍 récupérer clé publique
    public static PublicKey getPublicKey(String user) {
        return publicKeys.get(user);
    }

    // ❓ vérifier
    public static boolean hasKey(String user) {
        return publicKeys.containsKey(user);
    }
}
