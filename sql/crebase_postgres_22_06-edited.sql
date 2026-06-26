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
- created_at: Date/heure de création du compte
- last_login: Date/heure de dernière connexion
- last_password_change: Date/heure du dernier changement de mot de passe
- failed_login_attempts: Nombre de tentatives échouées (pour sécurité)
- account_locked_until: Date/heure du déblocage du compte (après X tentatives)
*/
CREATE TABLE UTILISATEUR (
    user_id SERIAL PRIMARY KEY,
    username VARCHAR(50) NOT NULL UNIQUE,
    email VARCHAR(100) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    public_key_rsa TEXT NOT NULL,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    last_login TIMESTAMP,
    last_password_change TIMESTAMP,
    failed_login_attempts INT DEFAULT 0,
    account_locked_until TIMESTAMP
);

-- Index pour recherche rapide par username et email
CREATE INDEX idx_utilisateur_username ON UTILISATEUR(username);
CREATE INDEX idx_utilisateur_email ON UTILISATEUR(email);


-- ============================================================
-- TABLE : MESSAGE
-- ============================================================
/*
Description: Stockage des messages chiffrés entre utilisateurs
- message_id: Identifiant unique auto-généré
- sender_id: ID de l'utilisateur qui envoie (FK UTILISATEUR)
- receiver_id: ID de l'utilisateur qui reçoit (FK UTILISATEUR)
- encrypted_content: Contenu du message chiffré avec AES (Base64)
- iv: Vecteur d'initialisation pour AES (16 bytes en hexadécimal)
- signature: Signature RSA SHA-256 du message (Base64)
- created_at: Date/heure d'envoi du message
- is_read: Indicateur si le message a été lu
- deleted_by_sender: Indicateur si l'expéditeur a supprimé
- deleted_by_receiver: Indicateur si le destinataire a supprimé

Sécurité:
- encrypted_content est toujours chiffré en AES-256-CBC
- signature prouve que c'est bien le sender qui a envoyé
- is_read sert pour les notifications
- deleted_by_* permet suppression logique (pas vraie suppression)
*/
CREATE TABLE MESSAGE (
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
    
    -- Contrainte : un message ne peut pas être envoyé à soi-même
    CONSTRAINT chk_different_users CHECK (sender_id != receiver_id)
);

-- Index pour recherche rapide de messages
CREATE INDEX idx_message_sender ON MESSAGE(sender_id);
CREATE INDEX idx_message_receiver ON MESSAGE(receiver_id);
CREATE INDEX idx_message_created ON MESSAGE(created_at DESC);
CREATE INDEX idx_message_conversation ON MESSAGE(sender_id, receiver_id, created_at DESC);


-- ============================================================
-- TABLE : SESSION_KEY
-- ============================================================
/*
Description: Stockage des clés de session AES pour chaque utilisateur
- key_id: Identifiant unique auto-généré
- user_id: ID de l'utilisateur propriétaire (FK UTILISATEUR)
- encrypted_aes_key: Clé AES chiffré avec la clé publique RSA (Base64)
- created_at: Date/heure de création de la clé de session
- expires_at: Date/heure d'expiration de la clé (pour rotation)

Sécurité:
- encrypted_aes_key est chiffré avec la clé publique RSA de l'user
- L'utilisateur peut déchiffrer avec sa clé privée (stockée localement)
- La clé expire après un certain temps (3600 secondes = 1 heure)
*/
CREATE TABLE SESSION_KEY (
    key_id SERIAL PRIMARY KEY,
    user_id INT NOT NULL REFERENCES UTILISATEUR(user_id) ON DELETE CASCADE,
    encrypted_aes_key TEXT NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    expires_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP + INTERVAL '1 hour'
);

-- Index pour recherche rapide des clés
CREATE INDEX idx_session_key_user ON SESSION_KEY(user_id);
CREATE INDEX idx_session_key_expires ON SESSION_KEY(expires_at);


-- ============================================================
-- VUES UTILES (optionnel mais recommandé)
-- ============================================================

-- Vue pour obtenir la liste des conversations (utilisateurs avec qui on a parlé)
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

-- Vue pour obtenir les messages non lus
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


-- ============================================================
-- CONTRAINTES DE SÉCURITÉ SUPPLÉMENTAIRES
-- ============================================================

-- Les usernames ne peuvent pas être vides
ALTER TABLE UTILISATEUR ADD CONSTRAINT chk_username_not_empty CHECK (username != '');

-- Les emails ne peuvent pas être vides
ALTER TABLE UTILISATEUR ADD CONSTRAINT chk_email_not_empty CHECK (email != '');

-- Les failed_login_attempts ne peuvent pas être négatifs
ALTER TABLE UTILISATEUR ADD CONSTRAINT chk_failed_login_positive CHECK (failed_login_attempts >= 0);


-- ============================================================
-- TRIGGERS (optionnel - pour audit et traçabilité)
-- ============================================================

-- Trigger pour mettre à jour last_login quand un user se connecte
-- (À implémenter en Java)

-- Trigger pour archive les messages supprimés
-- (À implémenter si vous voulez garder un backup)


-- ============================================================
-- DONNÉES DE TEST (optionnel)
-- ============================================================

-- Insérer 2 utilisateurs de test (mots de passe hashés avec bcrypt)
INSERT INTO UTILISATEUR (username, email, password_hash, public_key_rsa)
VALUES 
    ('alice', 'alice@example.com', '$2a$12$R9h/cIPz0gi.URNN3kh2OPST9/PgBkqquzi.Ss7KIUgO2t0jWMUga', 'MIIBIjANBgkqhkiG9w0BAQEFAAOCAQ8AMIIBCgKCAQEA...'),
    ('bob', 'bob@example.com', '$2a$12$N4K7mL9pQqZ2xJ5R8vH1YeSt4/OsC0mP1q2W9xY3aZ4bC5dE6fG7H', 'MIIBIjANBgkqhkiG9w0BAQEFAAOCAQ8AMIIBCgKCAQEA...');

-- Insérer un message de test
-- INSERT INTO MESSAGE (sender_id, receiver_id, encrypted_content, iv, signature)
-- VALUES (1, 2, 'U2FsdGVkX1+w8dKZ3...', 'a1b2c3d4e5f6...', 'xL3d5K+qR2...');

-- Insérer une clé de session de test
-- INSERT INTO SESSION_KEY (user_id, encrypted_aes_key)
-- VALUES (1, 'MIIBIjANBgkqhkiG9w0BAQEFAAOCAQ8A...');


-- ============================================================
-- STATISTIQUES ET VÉRIFICATIONS
-- ============================================================

-- Vérifier la structure des tables
-- \d UTILISATEUR
-- \d MESSAGE
-- \d SESSION_KEY

-- Vérifier les index
-- \di

-- Vérifier les contraintes
-- SELECT constraint_name FROM information_schema.table_constraints WHERE table_name='utilisateur';