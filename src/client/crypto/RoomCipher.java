package client.crypto;

import serveur.security.RSAKeyManager;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.util.Map;

/**
 * Chiffrement de groupe pour les messages de salon.
 *
 * Même schéma hybride que les messages privés, généralisé à N destinataires :
 *  - une clé AES-256 ALÉATOIRE est générée pour CHAQUE message (jamais la clé
 *    de session personnelle : la partager reviendrait à donner accès aux
 *    messages privés de l'expéditeur) ;
 *  - le contenu est chiffré en AES-256-GCM avec cette clé et un nonce aléatoire
 *    (le tag d'authentification GCM fait échouer le déchiffrement de tout
 *    payload altéré) ;
 *  - la clé AES est enveloppée (RSA-2048 OAEP) avec la clé publique de chaque
 *    membre du salon, expéditeur inclus (nécessaire pour relire l'historique
 *    rejoué au JOIN_SERVER).
 *
 * Format du payload (le serveur le relaie et l'historise tel quel, opaque) :
 *   ENC|&lt;iv_hex&gt;|&lt;ciphertext_base64&gt;|&lt;user1&gt;=&lt;cléEnveloppée1&gt;,&lt;user2&gt;=&lt;cléEnveloppée2&gt;,...
 *
 * Les séparateurs sont sûrs : hex et Base64 ne contiennent ni '|' ni ',',
 * et le '=' de padding Base64 n'apparaît qu'après le premier '=' de l'entrée
 * (découpage avec limite 2).
 */
public final class RoomCipher {

    public static final String PREFIX = "ENC|";
    public static final String UNDECIPHERABLE = "[message chiffre indechiffrable]";

    private RoomCipher() {}

    /** Chiffre {@code plaintext} pour l'ensemble des destinataires (username → clé publique). */
    public static String seal(String plaintext, Map<String, PublicKey> recipients) throws Exception {
        if (recipients == null || recipients.isEmpty()) {
            throw new IllegalArgumentException("Aucun destinataire avec une cle publique valide.");
        }
        SecretKey messageKey = AESUtil.generateKey();
        byte[] iv = AESUtil.generateIv();
        String ciphertext = AESUtil.encrypt(plaintext, messageKey, iv);

        StringBuilder entries = new StringBuilder();
        for (Map.Entry<String, PublicKey> recipient : recipients.entrySet()) {
            String wrappedKey = RSAKeyManager.encryptWithPublicKey(
                    messageKey.getEncoded(), recipient.getValue());
            if (entries.length() > 0) entries.append(',');
            entries.append(recipient.getKey()).append('=').append(wrappedKey);
        }
        return PREFIX + AESUtil.ivToHex(iv) + "|" + ciphertext + "|" + entries;
    }

    public static boolean isSealed(String payload) {
        return payload != null && payload.startsWith(PREFIX);
    }

    /**
     * Déchiffre un payload scellé pour {@code username} avec sa clé privée RSA.
     * Échoue si aucune clé n'a été enveloppée pour cet utilisateur
     * (membre ajouté après l'envoi, par exemple).
     */
    public static String open(String payload, String username, PrivateKey privateKey) throws Exception {
        String[] parts = payload.split("\\|", 4);
        if (parts.length != 4) {
            throw new IllegalArgumentException("Payload de salon mal forme.");
        }
        byte[] iv = AESUtil.hexToIv(parts[1]);
        for (String entry : parts[3].split(",")) {
            String[] kv = entry.split("=", 2);
            if (kv.length == 2 && kv[0].equals(username)) {
                byte[] keyBytes = RSAKeyManager.decryptWithPrivateKey(kv[1], privateKey);
                SecretKey messageKey = new SecretKeySpec(keyBytes, "AES");
                return AESUtil.decrypt(parts[2], messageKey, iv);
            }
        }
        throw new IllegalStateException("Aucune cle enveloppee pour " + username + ".");
    }
}
