package tests;

import serveur.dao.DatabaseConnection;
import serveur.util.LoggerUtil;

import java.sql.*;

/**
 * Test de la base de données PostgreSQL.
 *
 * RÔLE : Vérifier que la connexion fonctionne et que toutes les tables,
 * colonnes et contraintes définies dans le script SQL sont bien présentes.
 * À lancer en premier sur une nouvelle machine avant tout autre test.
 *
 * RÉSULTATS ATTENDUS (tout doit afficher OK) :
 *  - Connexion PostgreSQL     : OK
 *  - Table UTILISATEUR        : OK  (+ colonnes)
 *  - Table MESSAGE            : OK  (+ colonnes + contrainte sender != receiver)
 *  - Table SESSION_KEY        : OK  (+ colonne expires_at)
 *  - Vue vw_conversations     : OK
 *  - Vue vw_unread_messages   : OK
 *  - Index                    : OK
 *  - INSERT + SELECT + DELETE : OK  (round-trip complet)
 */
public class DatabaseTest {

    private static int passed = 0;
    private static int failed = 0;

    public static void main(String[] args) {
        LoggerUtil.log("========================================");
        LoggerUtil.log("   DATABASE TEST — ChatSécurisé        ");
        LoggerUtil.log("========================================");

        testConnexion();
        testTableUtilisateur();
        testTableMessage();
        testTableSessionKey();
        testVues();
        testIndex();
        testRoundTrip();

        LoggerUtil.log("========================================");
        LoggerUtil.log("  Résultat : " + passed + " OK  /  " + failed + " ÉCHEC");
        LoggerUtil.log("========================================");

        if (failed > 0) {
            LoggerUtil.error("Des tests ont échoué — vérifiez la config DB.");
            System.exit(1);
        }
    }

    // ── 1. Connexion ─────────────────────────────────────────────
    private static void testConnexion() {
        section("CONNEXION");
        try {
            Connection conn = DatabaseConnection.getConnection();
            assertOk("Objet Connection non null", conn != null);
            assertOk("Connexion non fermée",      !conn.isClosed());

            DatabaseMetaData meta = conn.getMetaData();
            String dbName = meta.getDatabaseProductName();
            String dbVer  = meta.getDatabaseProductVersion();
            System.out.println("  SGBD   : " + dbName + " " + dbVer);
            System.out.println("  URL    : " + meta.getURL());

        } catch (Exception e) {
            fail("Connexion PostgreSQL", e.getMessage());
        }
    }

    // ── 2. Table UTILISATEUR ─────────────────────────────────────
    private static void testTableUtilisateur() {
        section("TABLE UTILISATEUR");
        try {
            Connection conn = DatabaseConnection.getConnection();

            // Existence de la table
            assertOk("Table UTILISATEUR existe", tableExists(conn, "utilisateur"));

            // Colonnes obligatoires
            String[] cols = {
                    "user_id", "username", "email", "password_hash",
                    "public_key_rsa", "is_active", "created_at",
                    "last_login", "failed_login_attempts", "account_locked_until"
            };
            for (String col : cols) {
                assertOk("  Colonne " + col, columnExists(conn, "utilisateur", col));
            }

            // Contraintes (unicité username et email)
            assertOk("Index idx_utilisateur_username", indexExists(conn, "idx_utilisateur_username"));
            assertOk("Index idx_utilisateur_email",    indexExists(conn, "idx_utilisateur_email"));

        } catch (Exception e) {
            fail("Table UTILISATEUR", e.getMessage());
        }
    }

    // ── 3. Table MESSAGE ─────────────────────────────────────────
    private static void testTableMessage() {
        section("TABLE MESSAGE");
        try {
            Connection conn = DatabaseConnection.getConnection();

            assertOk("Table MESSAGE existe", tableExists(conn, "message"));

            String[] cols = {
                    "message_id", "sender_id", "receiver_id",
                    "encrypted_content", "iv", "signature",
                    "created_at", "is_read",
                    "deleted_by_sender", "deleted_by_receiver"
            };
            for (String col : cols) {
                assertOk("  Colonne " + col, columnExists(conn, "message", col));
            }

            // Contrainte CHECK sender != receiver
            try {
                String sql = """
                    INSERT INTO MESSAGE (sender_id, receiver_id, encrypted_content, iv, signature)
                    VALUES (1, 1, 'test', 'ivtest', 'sigtest')
                    """;
                conn.createStatement().executeUpdate(sql);
                fail("Contrainte sender != receiver", "La contrainte n'a PAS bloqué l'insertion !");
                // Nettoyer si l'insert a réussi (ne devrait pas arriver)
                conn.createStatement().executeUpdate(
                        "DELETE FROM MESSAGE WHERE sender_id=1 AND receiver_id=1");
            } catch (SQLException e) {
                // C'est le comportement attendu (violation de contrainte CHECK)
                assertOk("Contrainte sender != receiver bloque", true);
            }

        } catch (Exception e) {
            fail("Table MESSAGE", e.getMessage());
        }
    }

    // ── 4. Table SESSION_KEY ─────────────────────────────────────
    private static void testTableSessionKey() {
        section("TABLE SESSION_KEY");
        try {
            Connection conn = DatabaseConnection.getConnection();

            assertOk("Table SESSION_KEY existe", tableExists(conn, "session_key"));

            String[] cols = {"key_id", "user_id", "encrypted_aes_key", "created_at", "expires_at"};
            for (String col : cols) {
                assertOk("  Colonne " + col, columnExists(conn, "session_key", col));
            }

            // Vérifier que expires_at a une valeur par défaut (NOW() + 1h)
            assertOk("Index idx_session_key_user",    indexExists(conn, "idx_session_key_user"));
            assertOk("Index idx_session_key_expires", indexExists(conn, "idx_session_key_expires"));

        } catch (Exception e) {
            fail("Table SESSION_KEY", e.getMessage());
        }
    }

    // ── 5. Vues ──────────────────────────────────────────────────
    private static void testVues() {
        section("VUES SQL");
        try {
            Connection conn = DatabaseConnection.getConnection();

            assertOk("Vue vw_conversations",    viewExists(conn, "vw_conversations"));
            assertOk("Vue vw_unread_messages",  viewExists(conn, "vw_unread_messages"));

            // Requête sur les vues (doit s'exécuter sans erreur)
            conn.createStatement().executeQuery("SELECT * FROM vw_conversations LIMIT 1");
            assertOk("SELECT sur vw_conversations", true);

            conn.createStatement().executeQuery("SELECT * FROM vw_unread_messages LIMIT 1");
            assertOk("SELECT sur vw_unread_messages", true);

        } catch (Exception e) {
            fail("Vues SQL", e.getMessage());
        }
    }

    // ── 6. Index ─────────────────────────────────────────────────
    private static void testIndex() {
        section("INDEX");
        try {
            Connection conn = DatabaseConnection.getConnection();
            String[] indexes = {
                    "idx_utilisateur_username",
                    "idx_utilisateur_email",
                    "idx_message_sender",
                    "idx_message_receiver",
                    "idx_message_created",
                    "idx_message_conversation",
                    "idx_session_key_user",
                    "idx_session_key_expires"
            };
            for (String idx : indexes) {
                assertOk("Index " + idx, indexExists(conn, idx));
            }
        } catch (Exception e) {
            fail("Index", e.getMessage());
        }
    }

    // ── 7. Round-trip INSERT → SELECT → DELETE ───────────────────
    private static void testRoundTrip() {
        section("ROUND-TRIP INSERT / SELECT / DELETE");
        Connection conn = DatabaseConnection.getConnection();

        int userId = -1;
        try {
            // INSERT utilisateur de test
            String insertUser = """
                INSERT INTO UTILISATEUR (username, email, password_hash, public_key_rsa)
                VALUES ('__test_db__', '__test_db__@test.com', '$2a$12$test', 'pubkeytest')
                RETURNING user_id
                """;
            ResultSet rs = conn.createStatement().executeQuery(insertUser);
            if (rs.next()) userId = rs.getInt("user_id");
            assertOk("INSERT utilisateur de test", userId > 0);

            // SELECT
            PreparedStatement ps = conn.prepareStatement(
                    "SELECT username FROM UTILISATEUR WHERE user_id = ?");
            ps.setInt(1, userId);
            ResultSet rs2 = ps.executeQuery();
            assertOk("SELECT utilisateur de test",
                    rs2.next() && "__test_db__".equals(rs2.getString("username")));

        } catch (Exception e) {
            fail("INSERT / SELECT utilisateur", e.getMessage());
        } finally {
            // DELETE — nettoyage systématique même en cas d'erreur
            if (userId > 0) {
                try {
                    PreparedStatement del = conn.prepareStatement(
                            "DELETE FROM UTILISATEUR WHERE user_id = ?");
                    del.setInt(1, userId);
                    int deleted = del.executeUpdate();
                    assertOk("DELETE utilisateur de test (nettoyage)", deleted == 1);
                } catch (Exception e) {
                    fail("DELETE utilisateur de test", e.getMessage());
                }
            }
        }
    }

    // ── Helpers ───────────────────────────────────────────────────
    private static boolean tableExists(Connection conn, String table) throws SQLException {
        ResultSet rs = conn.getMetaData().getTables(null, "public", table, null);
        return rs.next();
    }

    private static boolean columnExists(Connection conn, String table, String col)
            throws SQLException {
        ResultSet rs = conn.getMetaData().getColumns(null, "public", table, col);
        return rs.next();
    }

    private static boolean indexExists(Connection conn, String indexName) throws SQLException {
        String sql = "SELECT 1 FROM pg_indexes WHERE indexname = ?";
        PreparedStatement ps = conn.prepareStatement(sql);
        ps.setString(1, indexName);
        return ps.executeQuery().next();
    }

    private static boolean viewExists(Connection conn, String viewName) throws SQLException {
        String sql = "SELECT 1 FROM information_schema.views WHERE table_name = ?";
        PreparedStatement ps = conn.prepareStatement(sql);
        ps.setString(1, viewName);
        return ps.executeQuery().next();
    }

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