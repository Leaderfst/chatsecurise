package serveur.security;

import commun.model.Utilisateur;
import serveur.service.UserService;
import serveur.util.LoggerUtil;

import javax.crypto.SecretKey;
import java.security.KeyPair;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.util.Arrays;

/**
 * Persistance de la paire RSA d'un utilisateur entre les sessions.
 *
 * La clé privée (PKCS#8, Base64) est chiffrée en AES-256-GCM avec la clé de
 * session dérivée du mot de passe (PBKDF2, voir SessionKeyDeriver) puis stockée
 * dans UTILISATEUR.encrypted_private_key / private_key_iv. Seul le détenteur du
 * mot de passe peut donc la déchiffrer — la base ne voit jamais la clé en clair.
 *
 * Conserver la même paire d'une connexion à l'autre rend déchiffrables :
 *  - les messages privés stockés hors-ligne (chiffrés pour l'ancienne clé publique) ;
 *  - l'historique des salons rejoué au JOIN (clés AES enveloppées par membre).
 */
public class KeyVault {

    private KeyVault() {}

    /**
     * Recharge la paire RSA stockée pour cet utilisateur, ou en génère et
     * persiste une nouvelle si absente / indéchiffrable (mot de passe changé,
     * clé corrompue, ancien compte sans clé stockée).
     * Met à jour {@code user.publicKeyRsa} si une nouvelle paire est générée.
     */
    public static KeyPair loadOrCreate(Utilisateur user, SecretKey sessionKey) throws Exception {
        UserService userService = new UserService();

        KeyPair existing = tryLoad(user, sessionKey, userService);
        if (existing != null) {
            LoggerUtil.log("Paire RSA persistante rechargee pour " + user.getUsername());
            return existing;
        }

        KeyPair keyPair = RSAKeyManager.generateKeyPair();
        persist(user, keyPair, sessionKey, userService);
        LoggerUtil.log("Nouvelle paire RSA generee et persistee pour " + user.getUsername());
        return keyPair;
    }

    private static KeyPair tryLoad(Utilisateur user, SecretKey sessionKey, UserService userService) {
        String publicKeyB64 = user.getPublicKeyRsa();
        if (publicKeyB64 == null || !publicKeyB64.matches("^[A-Za-z0-9+/=]{100,}$")) {
            return null;
        }
        String[] material = userService.getPrivateKeyMaterial(user.getUserId());
        if (material == null) {
            return null;
        }
        try {
            byte[] iv = AESManager.hexToIv(material[1]);
            String privateKeyB64 = AESManager.decrypt(material[0], sessionKey, iv);
            PrivateKey privateKey = RSAKeyManager.stringToPrivateKey(privateKeyB64);
            PublicKey publicKey   = RSAKeyManager.stringToPublicKey(publicKeyB64);

            // Vérifier que les deux moitiés correspondent (aller-retour RSA)
            byte[] probe = {42, 7, 99};
            byte[] back = RSAKeyManager.decryptWithPrivateKey(
                    RSAKeyManager.encryptWithPublicKey(probe, publicKey), privateKey);
            if (!Arrays.equals(probe, back)) {
                LoggerUtil.warn("Paire RSA stockee incoherente pour " + user.getUsername());
                return null;
            }
            return new KeyPair(publicKey, privateKey);
        } catch (Exception e) {
            LoggerUtil.warn("Cle privee stockee indechiffrable pour " + user.getUsername()
                    + " : " + e.getMessage());
            return null;
        }
    }

    /** Chiffre la clé privée avec la clé de session et persiste la paire en base. */
    public static void persist(Utilisateur user, KeyPair keyPair, SecretKey sessionKey,
                               UserService userService) throws Exception {
        byte[] iv = AESManager.generateIv();
        String encryptedPrivateKey = AESManager.encrypt(
                RSAKeyManager.privateKeyToString(keyPair.getPrivate()), sessionKey, iv);
        String publicKeyB64 = RSAKeyManager.publicKeyToString(keyPair.getPublic());
        userService.updateKeyMaterial(user.getUserId(), publicKeyB64,
                encryptedPrivateKey, AESManager.ivToHex(iv));
        user.setPublicKeyRsa(publicKeyB64);
    }
}
