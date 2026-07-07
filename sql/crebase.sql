/*==============================================================*/
/* Nom de SGBD : PostgreSQL 13+                                 */
/* Date de création : 22/06/2026                                */
/* Description : Chat Sécurisé Multi-utilisateurs               */
/*==============================================================*/

-- ============================================================
-- DROP TABLES (en cas de recréation)
-- ============================================================
DROP TABLE IF EXISTS MESSAGE CASCADE;
DROP TABLE IF EXISTS SESSION_KEY CASCADE;
DROP TABLE IF EXISTS USER_SERVER_ACCESS CASCADE;
DROP TABLE IF EXISTS UTILISATEUR CASCADE;

-- ============================================================
-- TABLE : UTILISATEUR
-- ============================================================
/*
Description: Stockage des informations des utilisateurs
- user_id: Identifiant unique auto-généré
- username: Pseudo unique (pour connexion)
- email: Email unique (pour vérification)
- password_hash: Hash sécurisé du mot de passe (bcrypt)
- public_key_rsa: Clé publique RSA en Base64 (pour chiffrement)
- is_active: Statut du compte (actif/désactivé)
- role: Role de l'utilisateur
- created_at: Date/heure de création du compte
- last_login: Date/heure de dernière connexion
- last_password_change: Date/heure du dernier changement de mot de passe
- failed_login_attempts: Nombre de tentatives échouées (pour sécurité)
- account_locked_until: Date/heure du déblocage du compte (après X tentatives)
*/
/*==============================================================*/
/* Initialisation PostgreSQL - Chat Securise                    */
/* Peut etre execute plusieurs fois sans detruire les donnees.  */
/* Compte admin par defaut : admin / admin123                   */
/* Changez ce mot de passe apres la premiere connexion.         */
/*==============================================================*/

CREATE TABLE IF NOT EXISTS UTILISATEUR (
                                           user_id SERIAL PRIMARY KEY,
                                           username VARCHAR(50) NOT NULL UNIQUE,
    email VARCHAR(100) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    public_key_rsa TEXT NOT NULL,
    encrypted_private_key TEXT,
    private_key_iv VARCHAR(64),
    role VARCHAR(20) NOT NULL DEFAULT 'USER',
    current_server_id INT,
    profile_picture_path TEXT,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    last_login TIMESTAMP,
    last_password_change TIMESTAMP,
    failed_login_attempts INT DEFAULT 0,
    account_locked_until TIMESTAMP,
    CONSTRAINT chk_username_not_empty CHECK (username != ''),
    CONSTRAINT chk_email_not_empty CHECK (email != ''),
    CONSTRAINT chk_failed_login_positive CHECK (failed_login_attempts >= 0),
    CONSTRAINT chk_utilisateur_role CHECK (role IN ('USER', 'ADMIN'))
    );

CREATE TABLE IF NOT EXISTS CHAT_SERVER (
                                           server_id SERIAL PRIMARY KEY,
                                           name VARCHAR(80) NOT NULL UNIQUE,
    description TEXT,
    host VARCHAR(120) NOT NULL DEFAULT 'localhost',
    port INT NOT NULL DEFAULT 5000,
    is_running BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
    );

ALTER TABLE UTILISATEUR ADD COLUMN IF NOT EXISTS role VARCHAR(20) NOT NULL DEFAULT 'USER';
ALTER TABLE UTILISATEUR ADD COLUMN IF NOT EXISTS current_server_id INT;
ALTER TABLE UTILISATEUR ADD COLUMN IF NOT EXISTS profile_picture_path TEXT;
-- Cle privee RSA chiffree en AES avec la cle de session derivee du mot de passe (PBKDF2).
-- Permet de conserver la meme paire RSA entre les connexions (messages hors-ligne dechiffrables).
ALTER TABLE UTILISATEUR ADD COLUMN IF NOT EXISTS encrypted_private_key TEXT;
ALTER TABLE UTILISATEUR ADD COLUMN IF NOT EXISTS private_key_iv VARCHAR(64);

DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1 FROM pg_constraint WHERE conname = 'chk_utilisateur_role'
    ) THEN
ALTER TABLE UTILISATEUR
    ADD CONSTRAINT chk_utilisateur_role CHECK (role IN ('USER', 'ADMIN'));
END IF;

    IF NOT EXISTS (
        SELECT 1 FROM pg_constraint WHERE conname = 'fk_utilisateur_current_server'
    ) THEN
ALTER TABLE UTILISATEUR
    ADD CONSTRAINT fk_utilisateur_current_server
        FOREIGN KEY (current_server_id)
            REFERENCES CHAT_SERVER(server_id)
            ON DELETE SET NULL;
END IF;
END $$;

CREATE TABLE IF NOT EXISTS MESSAGE (
                                       message_id SERIAL PRIMARY KEY,
                                       sender_id INT NOT NULL REFERENCES UTILISATEUR(user_id) ON DELETE CASCADE,
    receiver_id INT NOT NULL REFERENCES UTILISATEUR(user_id) ON DELETE CASCADE,
    encrypted_content TEXT NOT NULL,
    iv VARCHAR(255) NOT NULL,
    signature VARCHAR(512) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    is_read BOOLEAN NOT NULL DEFAULT FALSE,
    deleted_by_sender BOOLEAN NOT NULL DEFAULT FALSE,
    deleted_by_receiver BOOLEAN NOT NULL DEFAULT FALSE,
    CONSTRAINT chk_different_users CHECK (sender_id != receiver_id)
    );

CREATE TABLE IF NOT EXISTS SESSION_KEY (
                                           key_id SERIAL PRIMARY KEY,
                                           user_id INT NOT NULL REFERENCES UTILISATEUR(user_id) ON DELETE CASCADE,
    encrypted_aes_key TEXT NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    expires_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP + INTERVAL '1 hour'
    );

CREATE TABLE IF NOT EXISTS USER_SERVER_ACCESS (
                                                  user_id INT NOT NULL REFERENCES UTILISATEUR(user_id) ON DELETE CASCADE,
    server_id INT NOT NULL REFERENCES CHAT_SERVER(server_id) ON DELETE CASCADE,
    granted_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (user_id, server_id)
    );

CREATE INDEX IF NOT EXISTS idx_utilisateur_username ON UTILISATEUR(username);
CREATE INDEX IF NOT EXISTS idx_utilisateur_email ON UTILISATEUR(email);
CREATE INDEX IF NOT EXISTS idx_utilisateur_role ON UTILISATEUR(role);
CREATE INDEX IF NOT EXISTS idx_utilisateur_current_server ON UTILISATEUR(current_server_id);
CREATE INDEX IF NOT EXISTS idx_chat_server_running ON CHAT_SERVER(is_running);
CREATE INDEX IF NOT EXISTS idx_user_server_access_user ON USER_SERVER_ACCESS(user_id);
CREATE INDEX IF NOT EXISTS idx_user_server_access_server ON USER_SERVER_ACCESS(server_id);
CREATE INDEX IF NOT EXISTS idx_message_sender ON MESSAGE(sender_id);
CREATE INDEX IF NOT EXISTS idx_message_receiver ON MESSAGE(receiver_id);
CREATE INDEX IF NOT EXISTS idx_message_created ON MESSAGE(created_at DESC);
CREATE INDEX IF NOT EXISTS idx_message_conversation ON MESSAGE(sender_id, receiver_id, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_session_key_user ON SESSION_KEY(user_id);
CREATE INDEX IF NOT EXISTS idx_session_key_expires ON SESSION_KEY(expires_at);

CREATE OR REPLACE VIEW vw_conversations AS
SELECT DISTINCT
    CASE
        WHEN m.sender_id = u.user_id THEN m.receiver_id
        ELSE m.sender_id
        END as other_user_id,
    u.user_id as current_user_id,
    MAX(m.created_at) as last_message_date
FROM MESSAGE m
         JOIN UTILISATEUR u ON (m.sender_id = u.user_id OR m.receiver_id = u.user_id)
WHERE (m.deleted_by_sender = FALSE OR m.deleted_by_receiver = FALSE)
GROUP BY other_user_id, current_user_id;

CREATE OR REPLACE VIEW vw_unread_messages AS
SELECT
    m.message_id,
    m.sender_id,
    m.receiver_id,
    m.created_at,
    u.username as sender_username
FROM MESSAGE m
         JOIN UTILISATEUR u ON m.sender_id = u.user_id
WHERE m.is_read = FALSE
  AND m.deleted_by_receiver = FALSE;

INSERT INTO CHAT_SERVER (name, description, host, port, is_running)
VALUES
    ('General', 'Salon principal', 'localhost', 5000, TRUE),
    ('Support', 'Aide et support', 'localhost', 5000, TRUE),
    ('Administration', 'Canal reserve aux annonces et operations', 'localhost', 5000, TRUE)
    ON CONFLICT (name) DO UPDATE
                              SET description = EXCLUDED.description,
                              host = EXCLUDED.host,
                              port = EXCLUDED.port,
                              updated_at = CURRENT_TIMESTAMP;

INSERT INTO UTILISATEUR
(username, email, password_hash, public_key_rsa, role, is_active)
VALUES
    (
        'admin',
        'admin@chatsecurise.local',
        '$2a$12$IBGzb2mnAdqY67KeYV7CeuMVPzFi1TsXxieje5KtbI1y0ux1xioAy',
        'ADMIN_PUBLIC_KEY_PLACEHOLDER',
        'ADMIN',
        TRUE
    )
    ON CONFLICT (username) DO UPDATE
                                  SET role = 'ADMIN',
                                  is_active = TRUE;
