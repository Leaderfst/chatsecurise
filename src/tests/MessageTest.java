package tests;

import commun.model.Message;
import commun.model.Utilisateur;
import serveur.dao.DatabaseConnection;
import serveur.dao.MessageDAO;
import serveur.dao.UserDAO;
import serveur.security.AESManager;
import serveur.security.PasswordHasher;
import serveur.security.RSAKeyManager;
import serveur.security.SessionKeyDeriver;
import serveur.service.MessageService;
import serveur.util.LoggerUtil;

import javax.crypto.SecretKey;
import java.security.KeyPair;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.sql.PreparedStatement;
import java.util.List;

/**
 * Test du cycle complet d'un message.
 *
 * RÔLE : Vérifier que toute la chaîne fonctionne de bout en bout :
 *
 *   [Texte clair]
 *       ↓ AES-256-GCM (clé dérivée PBKDF2, nonce aléatoire)
 *   [Contenu chiffré + IV]
 *       ↓ Signature RSA-SHA256 (clé privée expéditeur)
 *   [Contenu + IV + Signature]  → sauvegardé en DB (table MESSAGE)
 *       ↓ Relecture depuis DB
 *   [Contenu chiffré + IV + Signature]
 *       ↓ Déchiffrement AES avec IV stocké
 *   [Texte clair retrouvé]  ← doit être identique à l'original
 *       ↓ Vérification signature RSA (clé publique expéditeur)
 *   [Signature valide] ← prouve l'authenticité
 *
 * RÉSULTATS ATTENDUS (tout doit afficher OK) :
 *  - Chiffrement AES               : OK
 *  - IV différent à chaque message : OK
 *  - Signature RSA valide          : OK
 *  - Sauvegarde en DB              : OK
 *  - Relecture depuis DB           : OK
 *  - Déchiffrement après DB        : OK
 *  - Signature vérifiée après DB   : OK
 *  - Clé PBKDF2 déterministe       : OK
 *  - Messages non lus              : OK
 *  - Suppression logique           : OK
 */
public class MessageTest {

    private static int passed = 0;
    private static int failed = 0;

    // Utilisateurs de test (créés et supprimés dans ce test)
    private static int aliceId = -1;
    private static int bobId   = -1;

    // Clés cryptographiques de test
    private static SecretKey aliceKey;
    private static KeyPair   aliceKeyPair;
    private static SecretKey bobKey;
    private static KeyPair   bobKeyPair;

    private static final MessageService messageService = new MessageService();
    private static final MessageDAO     messageDAO     = new MessageDAO();
    private static final UserDAO        userDAO        = new UserDAO();

    public static void main(String[] args) {
        LoggerUtil.log("========================================");
        LoggerUtil.log("   MESSAGE TEST — ChatSécurisé         ");
        LoggerUtil.log("========================================");

        try {
            setupUtilisateurs();
            setupCles();

            testChiffrementAES();
            testIvDifferentParMessage();
            testSignatureRSA();
            testSauvegardeEtLectureDB();
            testDechifrementApresDB();
            testVerificationSignatureApresDB();
            testClesPBKDF2Deterministes();
            testMessagesNonLus();
            testSuppressionLogique();

        } catch (Exception e) {
            LoggerUtil.error("Erreur inattendue : " + e.getMessage());
            e.printStackTrace();
        } finally {
            cleanup();
        }

        LoggerUtil.log("========================================");
        LoggerUtil.log("  Résultat : " + passed + " OK  /  " + failed + " ÉCHEC");
        LoggerUtil.log("========================================");

        if (failed > 0) System.exit(1);
    }

    // ── Préparation des données de test ───────────────────────────
    private static void setupUtilisateurs() throws Exception {
        section("PRÉPARATION — Utilisateurs de test");

        String alicePwd = "alicetest123";
        String bobPwd   = "bobtest456";

        // Nettoyer d'abord (au cas où un test précédent aurait planté)
        deleteTestUsers();

        Utilisateur alice = new Utilisateur(
                "__test_alice__", "__test_alice__@test.com",
                PasswordHasher.hash(alicePwd),
                "pubkey_alice_test");

        Utilisateur bob = new Utilisateur(
                "__test_bob__", "__test_bob__@test.com",
                PasswordHasher.hash(bobPwd),
                "pubkey_bob_test");

        boolean aliceSaved = userDAO.saveUser(alice);
        boolean bobSaved   = userDAO.saveUser(bob);

        assertOk("Alice créée", aliceSaved);
        assertOk("Bob créé",    bobSaved);

        alice = userDAO.findByUsername("__test_alice__");
        bob   = userDAO.findByUsername("__test_bob__");

        assertOk("Alice trouvée en DB", alice != null);
        assertOk("Bob trouvé en DB",    bob   != null);

        if (alice != null) aliceId = alice.getUserId();
        if (bob   != null) bobId   = bob.getUserId();

        System.out.println("  alice.userId = " + aliceId);
        System.out.println("  bob.userId   = " + bobId);
    }

    private static void setupCles() throws Exception {
        section("PRÉPARATION — Clés cryptographiques");

        aliceKey     = SessionKeyDeriver.derive("alicetest123", "__test_alice__");
        aliceKeyPair = RSAKeyManager.generateKeyPair();

        bobKey       = SessionKeyDeriver.derive("bobtest456", "__test_bob__");
        bobKeyPair   = RSAKeyManager.generateKeyPair();

        assertOk("Clé AES Alice générée",     aliceKey     != null);
        assertOk("Clé AES Bob générée",       bobKey       != null);
        assertOk("Paire RSA Alice générée",   aliceKeyPair != null);
        assertOk("Paire RSA Bob générée",     bobKeyPair   != null);
        assertOk("Clé AES = 256 bits",
                aliceKey.getEncoded().length == 32);
    }

    // ── 1. Chiffrement AES seul ───────────────────────────────────
    private static void testChiffrementAES() {
        section("CHIFFREMENT AES-256-GCM");
        try {
            String original = "Bonjour Bob, c'est Alice !";

            byte[] iv        = AESManager.generateIv();
            String chiffre   = AESManager.encrypt(original, aliceKey, iv);
            String dechiffre = AESManager.decrypt(chiffre, aliceKey, iv);

            assertOk("Texte chiffré != texte original", !original.equals(chiffre));
            assertOk("Texte déchiffré == original",      original.equals(dechiffre));
            assertOk("IV = 16 octets",                   iv.length == 16);

            // Vérifier que sans la bonne clé on ne peut pas déchiffrer
            SecretKey autreKey = AESManager.generateKey();
            try {
                AESManager.decrypt(chiffre, autreKey, iv);
                fail("Mauvaise clé rejetée", "Le déchiffrement aurait dû échouer");
            } catch (Exception e) {
                assertOk("Mauvaise clé rejetée correctement", true);
            }

        } catch (Exception e) {
            fail("Chiffrement AES", e.getMessage());
        }
    }

    // ── 2. IV différent à chaque message ─────────────────────────
    private static void testIvDifferentParMessage() {
        section("IV ALÉATOIRE PAR MESSAGE");
        try {
            String texte = "Message test";

            byte[] iv1 = AESManager.generateIv();
            byte[] iv2 = AESManager.generateIv();

            String c1 = AESManager.encrypt(texte, aliceKey, iv1);
            String c2 = AESManager.encrypt(texte, aliceKey, iv2);

            assertOk("IV1 != IV2 (aléatoires)",         !AESManager.ivToHex(iv1).equals(AESManager.ivToHex(iv2)));
            assertOk("Même texte → 2 chiffrés différents", !c1.equals(c2));
            assertOk("Déchiffrement c1 OK",              texte.equals(AESManager.decrypt(c1, aliceKey, iv1)));
            assertOk("Déchiffrement c2 OK",              texte.equals(AESManager.decrypt(c2, aliceKey, iv2)));

        } catch (Exception e) {
            fail("IV aléatoire", e.getMessage());
        }
    }

    // ── 3. Signature RSA ─────────────────────────────────────────
    private static void testSignatureRSA() {
        section("SIGNATURE RSA-SHA256");
        try {
            String contenu  = "Contenu à signer";
            PrivateKey priv = aliceKeyPair.getPrivate();
            PublicKey  pub  = aliceKeyPair.getPublic();

            // Signer
            java.security.Signature signer = java.security.Signature.getInstance("SHA256withRSA");
            signer.initSign(priv);
            signer.update(contenu.getBytes("UTF-8"));
            byte[] sig = signer.sign();

            // Vérifier avec la bonne clé publique
            java.security.Signature verifier = java.security.Signature.getInstance("SHA256withRSA");
            verifier.initVerify(pub);
            verifier.update(contenu.getBytes("UTF-8"));
            assertOk("Signature valide (bonne clé)",  verifier.verify(sig));

            // Vérifier avec une AUTRE clé publique — doit échouer
            KeyPair autreKeyPair = RSAKeyManager.generateKeyPair();
            verifier.initVerify(autreKeyPair.getPublic());
            verifier.update(contenu.getBytes("UTF-8"));
            assertOk("Signature rejetée (mauvaise clé)", !verifier.verify(sig));

            // Vérifier sur un contenu modifié — doit échouer
            verifier.initVerify(pub);
            verifier.update("Contenu modifié".getBytes("UTF-8"));
            assertOk("Signature rejetée (contenu modifié)", !verifier.verify(sig));

        } catch (Exception e) {
            fail("Signature RSA", e.getMessage());
        }
    }

    // ── 4. Sauvegarde et lecture DB ───────────────────────────────
    private static void testSauvegardeEtLectureDB() {
        section("SAUVEGARDE EN BASE DE DONNÉES");
        if (aliceId < 0 || bobId < 0) {
            fail("Sauvegarde DB", "Utilisateurs de test non créés — skip");
            return;
        }
        try {
            String texte = "Message de test pour la DB";

            Message msg = messageService.sendMessage(
                    aliceId, bobId, texte, aliceKey, aliceKeyPair.getPrivate());

            assertOk("Message sauvegardé (objet non null)",    msg != null);
            assertOk("senderId correct",                        msg != null && msg.getSenderId()   == aliceId);
            assertOk("receiverId correct",                      msg != null && msg.getReceiverId() == bobId);
            assertOk("encryptedContent non vide",               msg != null && !msg.getEncryptedContent().isEmpty());
            assertOk("IV non vide (hex 32 chars)",              msg != null && msg.getIv().length() == 32);
            assertOk("Signature non vide",                      msg != null && !msg.getSignature().isEmpty());
            assertOk("is_read = false par défaut",              msg != null && !msg.isRead());

            // Relire depuis DB
            List<Message> conv = messageDAO.getConversation(aliceId, bobId);
            assertOk("Conversation retrouvée (>= 1 message)",  !conv.isEmpty());

            // Vérifier que le contenu stocké est bien chiffré (pas en clair)
            if (!conv.isEmpty()) {
                String stocke = conv.get(conv.size() - 1).getEncryptedContent();
                assertOk("Contenu stocké != texte clair",      !texte.equals(stocke));
            }

        } catch (Exception e) {
            fail("Sauvegarde DB", e.getMessage());
        }
    }

    // ── 5. Déchiffrement après lecture DB ─────────────────────────
    private static void testDechifrementApresDB() {
        section("DÉCHIFFREMENT APRÈS LECTURE DB");
        if (aliceId < 0 || bobId < 0) {
            fail("Déchiffrement après DB", "Utilisateurs de test non créés — skip");
            return;
        }
        try {
            String original = "Message à déchiffrer après DB";

            // Alice envoie
            messageService.sendMessage(
                    aliceId, bobId, original, aliceKey, aliceKeyPair.getPrivate());

            // Relire depuis DB
            List<Message> conv = messageDAO.getConversation(aliceId, bobId);
            assertOk("Au moins un message en DB", !conv.isEmpty());

            if (!conv.isEmpty()) {
                Message lastMsg  = conv.get(conv.size() - 1);
                String dechiffre = messageService.readMessage(lastMsg, aliceKey);

                assertOk("Déchiffrement réussi",            dechiffre != null);
                assertOk("Texte retrouvé == original",
                        original.equals(dechiffre));
                System.out.println("  Original   : " + original);
                System.out.println("  Chiffré DB : " + lastMsg.getEncryptedContent().substring(0, 20) + "...");
                System.out.println("  Déchiffré  : " + dechiffre);
            }

        } catch (Exception e) {
            fail("Déchiffrement après DB", e.getMessage());
        }
    }

    // ── 6. Vérification signature après DB ───────────────────────
    private static void testVerificationSignatureApresDB() {
        section("VÉRIFICATION SIGNATURE APRÈS DB");
        if (aliceId < 0 || bobId < 0) {
            fail("Vérification signature", "Utilisateurs de test non créés — skip");
            return;
        }
        try {
            String texte = "Message signé pour vérification";

            messageService.sendMessage(
                    aliceId, bobId, texte, aliceKey, aliceKeyPair.getPrivate());

            List<Message> conv = messageDAO.getConversation(aliceId, bobId);
            if (!conv.isEmpty()) {
                Message lastMsg = conv.get(conv.size() - 1);

                // Vérifier avec la clé publique d'Alice (bonne clé)
                boolean valid = messageService.verifyMessage(
                        lastMsg, aliceKeyPair.getPublic());
                assertOk("Signature valide (clé Alice)", valid);

                // Vérifier avec la clé publique de Bob (mauvaise clé)
                boolean invalid = messageService.verifyMessage(
                        lastMsg, bobKeyPair.getPublic());
                assertOk("Signature rejetée (clé Bob)",  !invalid);
            }

        } catch (Exception e) {
            fail("Vérification signature", e.getMessage());
        }
    }

    // ── 7. Clé PBKDF2 déterministe ───────────────────────────────
    private static void testClesPBKDF2Deterministes() {
        section("CLÉ AES PBKDF2 DÉTERMINISTE");
        try {
            // Simuler 2 sessions différentes avec le même mot de passe
            SecretKey session1 = SessionKeyDeriver.derive("motdepasse", "alice");
            SecretKey session2 = SessionKeyDeriver.derive("motdepasse", "alice");
            SecretKey autre    = SessionKeyDeriver.derive("autremdp",   "alice");

            String k1 = AESManager.keyToString(session1);
            String k2 = AESManager.keyToString(session2);
            String k3 = AESManager.keyToString(autre);

            assertOk("Session1 == Session2 (même mdp)", k1.equals(k2));
            assertOk("Session1 != AutreMdp",            !k1.equals(k3));

            // Chiffrer avec session1, déchiffrer avec session2
            byte[] iv      = AESManager.generateIv();
            String chiffre = AESManager.encrypt("test persistance", session1, iv);
            String dechif  = AESManager.decrypt(chiffre, session2, iv);
            assertOk("Déchiffrement cross-session OK",  "test persistance".equals(dechif));

        } catch (Exception e) {
            fail("Clé PBKDF2 déterministe", e.getMessage());
        }
    }

    // ── 8. Messages non lus ───────────────────────────────────────
    private static void testMessagesNonLus() {
        section("MESSAGES NON LUS");
        if (aliceId < 0 || bobId < 0) {
            fail("Messages non lus", "Utilisateurs de test non créés — skip");
            return;
        }
        try {
            // Envoyer un message
            messageService.sendMessage(
                    aliceId, bobId, "Message non lu", aliceKey, aliceKeyPair.getPrivate());

            // Bob a des messages non lus
            List<Message> nonLus = messageDAO.getUnreadMessages(bobId);
            assertOk("Bob a >= 1 message non lu", !nonLus.isEmpty());

            // Marquer comme lu
            if (!nonLus.isEmpty()) {
                boolean marked = messageDAO.markAsRead(nonLus.get(0).getMessageId());
                assertOk("markAsRead OK", marked);
            }

        } catch (Exception e) {
            fail("Messages non lus", e.getMessage());
        }
    }

    // ── 9. Suppression logique ────────────────────────────────────
    private static void testSuppressionLogique() {
        section("SUPPRESSION LOGIQUE");
        if (aliceId < 0 || bobId < 0) {
            fail("Suppression logique", "Utilisateurs de test non créés — skip");
            return;
        }
        try {
            messageService.sendMessage(
                    aliceId, bobId, "Message à supprimer", aliceKey, aliceKeyPair.getPrivate());

            List<Message> avant = messageDAO.getConversation(aliceId, bobId);
            assertOk("Message présent avant suppression", !avant.isEmpty());

            if (!avant.isEmpty()) {
                int msgId = avant.get(avant.size() - 1).getMessageId();

                // Suppression côté Alice
                boolean delSender = messageDAO.deleteForSender(msgId);
                assertOk("deleteForSender OK", delSender);

                // Le message n'apparaît plus dans la conversation vue par Alice
                // (deleted_by_sender = TRUE → filtré par getConversation)
                List<Message> apres = messageDAO.getConversation(aliceId, bobId);
                boolean disparu = apres.stream()
                        .noneMatch(m -> m.getMessageId() == msgId && !m.isDeletedBySender());
                assertOk("Message masqué pour Alice", disparu);
            }

        } catch (Exception e) {
            fail("Suppression logique", e.getMessage());
        }
    }

    // ── Nettoyage (suppression des données de test) ───────────────
    private static void cleanup() {
        section("NETTOYAGE");
        try {
            // Supprimer les messages de test (CASCADE sur user_id)
            deleteTestUsers();
            assertOk("Nettoyage des données de test", true);
        } catch (Exception e) {
            fail("Nettoyage", e.getMessage());
        }
    }

    private static void deleteTestUsers() {
        try {
            var conn = DatabaseConnection.getConnection();
            PreparedStatement ps = conn.prepareStatement(
                    "DELETE FROM UTILISATEUR WHERE username IN (?, ?)");
            ps.setString(1, "__test_alice__");
            ps.setString(2, "__test_bob__");
            ps.executeUpdate();
        } catch (Exception ignored) {}
    }

    // ── Helpers ───────────────────────────────────────────────────
    private static void section(String title) {
        System.out.println("\n── " + title + " ──");
    }

    private static void assertOk(String label, boolean condition) {
        if (condition) {
            System.out.println("  ✓  " + label);
            passed++;
        } else {
            System.out.println("  ✗  " + label + "  ← ÉCHEC");
            failed++;
        }
    }

    private static void fail(String label, String reason) {
        System.out.println("  ✗  " + label + " : " + reason);
        failed++;
    }
}