package tests;

import client.crypto.RoomCipher;
import serveur.security.RSAKeyManager;
import serveur.util.LoggerUtil;

import java.security.KeyPair;
import java.security.PublicKey;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Test du chiffrement de groupe des salons (RoomCipher).
 * Pur crypto — ne nécessite pas la base de données.
 *
 * Vérifie :
 *  - chiffrement d'un message pour 3 membres, déchiffrement par chacun ;
 *  - un non-membre (paire RSA valide mais non destinataire) ne peut pas lire ;
 *  - toute altération est rejetée : nonce (tag GCM), ciphertext (tag GCM),
 *    clé enveloppée (RSA-OAEP) — avec CBC, l'altération du nonce/IV passait
 *    inaperçue (premier bloc garblé seulement) ;
 *  - le contenu chiffré ne contient pas le texte en clair.
 */
public class RoomCryptoTest {

    public static void main(String[] args) throws Exception {
        LoggerUtil.log("=== Test RoomCipher (chiffrement de salon) ===");

        KeyPair alice   = RSAKeyManager.generateKeyPair();
        KeyPair bob     = RSAKeyManager.generateKeyPair();
        KeyPair charlie = RSAKeyManager.generateKeyPair();
        KeyPair intrus  = RSAKeyManager.generateKeyPair();

        Map<String, PublicKey> membres = new LinkedHashMap<>();
        membres.put("alice", alice.getPublic());
        membres.put("bob", bob.getPublic());
        membres.put("charlie", charlie.getPublic());

        String message = "Reunion demain 10h — salle B12 : sujet confidentiel.";
        String sealed = RoomCipher.seal(message, membres);
        LoggerUtil.log("Payload scelle : " + sealed.substring(0, Math.min(80, sealed.length())) + "...");

        check(RoomCipher.isSealed(sealed), "payload reconnu comme scelle");
        check(!sealed.contains(message), "le texte en clair n'apparait pas dans le payload");

        check(message.equals(RoomCipher.open(sealed, "alice", alice.getPrivate())),
                "alice dechiffre son message");
        check(message.equals(RoomCipher.open(sealed, "bob", bob.getPrivate())),
                "bob dechiffre le message");
        check(message.equals(RoomCipher.open(sealed, "charlie", charlie.getPrivate())),
                "charlie dechiffre le message");

        boolean refused = false;
        try {
            RoomCipher.open(sealed, "intrus", intrus.getPrivate());
        } catch (Exception e) {
            refused = true;
        }
        check(refused, "un non-membre est rejete (aucune cle enveloppee)");

        // Mauvaise cle privee sur une entree existante
        boolean wrongKey = false;
        try {
            RoomCipher.open(sealed, "bob", intrus.getPrivate());
        } catch (Exception e) {
            wrongKey = true;
        }
        check(wrongKey, "une mauvaise cle privee ne dechiffre pas");

        // Nonce altere : le tag d'authentification GCM doit rejeter
        // (avec CBC, cette alteration passait inapercue : premier bloc garble)
        boolean ivTampered = false;
        try {
            RoomCipher.open(sealed.replaceFirst("\\|[0-9a-f]{4}", "|beef"), "alice", alice.getPrivate());
        } catch (Exception e) {
            ivTampered = true;
        }
        check(ivTampered, "un nonce altere est rejete (tag GCM)");

        // Ciphertext altere : idem, rejet par le tag GCM
        String[] parts = sealed.split("\\|", 4);
        char cc = parts[2].charAt(5);
        parts[2] = parts[2].substring(0, 5) + (cc == 'A' ? 'B' : 'A') + parts[2].substring(6);
        boolean ctTampered = false;
        try {
            RoomCipher.open(String.join("|", parts), "alice", alice.getPrivate());
        } catch (Exception e) {
            ctTampered = true;
        }
        check(ctTampered, "un ciphertext altere est rejete (tag GCM)");

        // Cle enveloppee alteree : le dechiffrement RSA-OAEP doit echouer
        int pos = sealed.length() - 10; // dans la derniere cle enveloppee (Base64)
        char c = sealed.charAt(pos);
        String tamperedPayload = sealed.substring(0, pos)
                + (c == 'A' ? 'B' : 'A') + sealed.substring(pos + 1);
        boolean keyTampered = false;
        try {
            RoomCipher.open(tamperedPayload, "charlie", charlie.getPrivate());
        } catch (Exception e) {
            keyTampered = true;
        }
        check(keyTampered, "une cle enveloppee alteree est rejetee (OAEP)");

        LoggerUtil.log("=== RoomCryptoTest : tous les tests OK ===");
    }

    private static void check(boolean ok, String label) {
        if (ok) {
            LoggerUtil.log("  [OK] " + label);
        } else {
            LoggerUtil.error("  [ECHEC] " + label);
            System.exit(1);
        }
    }
}
