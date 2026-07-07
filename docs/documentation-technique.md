# Documentation technique — Chat Sécurisé (Relay)

Application de messagerie instantanée client/serveur avec chiffrement hybride
(AES-256 + RSA-2048), développée en Java 21 (Swing + FlatLaf) avec persistance
PostgreSQL. Projet du module **Sécurité des Systèmes d'Information** (Master TDSI).

Documents complémentaires :
- [`README.md`](../README.md) — présentation, installation, flux cryptographiques illustrés
- [`docs/secure-chat-architecture.md`](secure-chat-architecture.md) — vue d'architecture synthétique
- [`docs/mcd-chat-securise.txt`](mcd-chat-securise.txt) / [`docs/mcd.png`](mcd.png) — modèle conceptuel de données

---

## 1. Vue d'ensemble

| Élément | Choix |
|---|---|
| Langage | Java 21 |
| UI | Swing + FlatLaf 3.5.4 (thème sombre, accent configurable) |
| Réseau | Sockets TCP, protocole texte ligne par ligne (UTF-8, `\n`) |
| Persistance | PostgreSQL 13+ via JDBC (driver 42.7.3) |
| Crypto | JCA : AES-256-GCM (authentifié), RSA-2048 OAEP, PBKDF2, SHA256withRSA ; BCrypt (`at.favre.lib:bcrypt` 0.10.2) |
| Build | Maven (`sourceDirectory=src`, plugins compiler 3.11.0 + exec 3.6.3) |

Deux exécutables partagent le même code source :

```
┌───────────────┐     TCP (texte, 1 cmd/ligne)   ┌────────────────────┐      JDBC      ┌─────────────┐
│  MainClient   │◄──────────────────────────────►│    MainServer      │◄──────────────►│ PostgreSQL  │
│  (Swing UI)   │                                │ ServerSocketHandler│                │ secure_chat │
│  ClientSocket │                                │  + ClientHandler×N │                └─────────────┘
└───────────────┘                                └────────────────────┘
      × N clients                                 OnlineUsersManager (état volatil en mémoire)
```

**Point important** : le client accède aussi directement à la base (services
`serveur.*` réutilisés via le classpath) pour l'authentification, les profils
et la récupération des clés publiques. Le socket TCP ne transporte que la
messagerie temps réel (présence, salons, messages privés).

---

## 2. Organisation du code

```
src/
├── main/                          Points d'entrée
│   ├── MainServer.java            Lit la config, démarre ServerSocketHandler
│   ├── MainClient.java            Installe le thème FlatLaf, ouvre LoginFrame
│   └── ServerSocketHandler.java   Boucle accept(), 1 thread ClientHandler/client
│
├── client/                        Application de bureau (Swing)
│   ├── view/                      LoginFrame, RegisterFrame, ChatFrame (~1200 lignes,
│   │                              layout 4 colonnes), ProfileFrame, ContactFrame
│   ├── controller/                LoginController, RegisterController, ProfileController, ChatController
│   ├── network/                   ClientSocket (envoi/réception lignes), Receiver, Sender
│   ├── crypto/                    AESUtil, RSAUtil, SignatureUtil, KeyGeneratorUtil,
│   │                              RoomCipher (chiffrement de groupe des salons)
│   ├── service/                   AuthService, UserService, MessageService (délèguent côté serveur)
│   ├── styles/                    Theme (palette, polices, icône), Components (avatars, bulles)
│   └── util/                      Session (singleton : user + clés en mémoire), Constants, Validator
│
├── commun/                        Partagé client ⇄ serveur
│   ├── model/                     Utilisateur, ChatServerInfo, Message, Profil, Notification…
│   ├── dto/                       LoginRequest/Response, RegisterRequest, MessageRequest/Response
│   ├── protocol/                  CommandType, RequestType, ResponseType (énumérations)
│   └── exception/                 AuthenticationException, CryptoException, DatabaseException
│
├── serveur/
│   ├── server/                    ClientHandler (protocole), OnlineUsersManager (présence + historique)
│   ├── service/                   AuthService, UserService, ChatServerService, MessageService, CryptoService
│   ├── repository/                UserRepository, ChatServerRepository, MessageRepository
│   ├── dao/                       DatabaseConnection (singleton JDBC + config), UserDAO,
│   │                              ChatServerDAO, MessageDAO, SessionKeyDAO, ConversationDAO
│   ├── security/                  PasswordHasher (BCrypt), SessionKeyDeriver (PBKDF2),
│   │                              AESManager, RSAKeyManager, KeyVault (paire RSA persistante)
│   └── util/                      LoggerUtil, Constants
│
├── resources/database.properties  Configuration centrale (DB, réseau, accent UI)
└── tests/                         AuthTest, CryptoTest, DatabaseTest, MessageTest (classes main)
```

Chaîne d'appel type : `view → controller → service → repository → dao → PostgreSQL`.
L'état temps réel (qui est en ligne, historique des salons) vit uniquement en
mémoire serveur dans `OnlineUsersManager`.

---

## 3. Modèle d'exécution

### Serveur

1. `MainServer` lit `server.host` / `server.port` (défaut 5000) via `DatabaseConnection.getConfig`.
2. `ServerSocketHandler.start()` boucle sur `accept()` ; chaque socket accepté
   crée un `ClientHandler` (implémente `Runnable`) lancé dans un **thread dédié**
   et ajouté à une `CopyOnWriteArrayList`.
3. `ClientHandler.run()` lit le socket ligne par ligne (`BufferedReader.readLine`)
   et dispatche selon le préfixe de commande (voir §4).
4. `OnlineUsersManager` (état statique) :
   - `ConcurrentHashMap<String, ClientHandler>` — *username → handler* ;
   - `ConcurrentHashMap<Integer, List<ServerMessage>>` — historique **en mémoire** des salons
     (rejoué à chaque `JOIN_SERVER`, perdu au redémarrage du serveur) ;
   - primitives de diffusion : `send` (ciblée), `broadcastToServer` (salon),
     `broadcastAll` (globale), `broadcastPresence` (émet `ONLINE_USERS:`).
5. À la déconnexion (fin de `readLine` ou exception) : `unregister`,
   remise à zéro de `current_server_id` en base, `broadcastPresence`, fermeture socket.

### Client

1. `MainClient` installe le thème (`Theme.install()`) puis ouvre `LoginFrame`.
2. Après login, `ChatFrame` ouvre un `ClientSocket` vers
   `client.connect.host:client.connect.port`, envoie `REGISTER:<username>`,
   et démarre un thread récepteur qui pousse chaque ligne reçue vers
   `ChatFrame.handleServerLine(...)` (mises à jour UI via `SwingUtilities.invokeLater`).
3. `Session` (singleton) conserve pour la durée de la session : l'utilisateur
   courant, la clé AES de session et la clé privée RSA — jamais persistées.

---

## 4. Protocole réseau

Texte UTF-8, une commande par ligne, champs séparés par `:`.
Aucune trame binaire, pas de TLS (voir limitations §8).

### Client → Serveur

| Commande | Effet côté serveur (`ClientHandler`) |
|---|---|
| `REGISTER:<username>` | Associe le socket au username, charge `userId`/rôle depuis la DB, répond `OK:Bienvenue <u>:<ROLE>`, diffuse la présence, **livre les messages hors-ligne en attente** (`MessageDAO.getUnreadMessages` puis `markAsRead`) |
| `JOIN_SERVER:<serverId>` | Vérifie existence, état `is_running` (les admins passent outre) et droit d'accès (`USER_SERVER_ACCESS`) ; répond `JOINED:` puis rejoue l'historique mémoire du salon |
| `LEAVE_SERVER` | Quitte le salon courant, répond `LEFT_SERVER` |
| `SERVER_MESSAGE:<contenu>` | Message de salon **chiffré côté client** (`RoomCipher`, payload opaque pour le serveur) : sauvé tel quel dans l'historique mémoire, diffusé aux membres connectés du salon (`FROM_SERVER:`), badge `SERVER_BADGE:` diffusé à tous |
| `TO:<dest>:<exp>:<payload>` | Message privé chiffré. Destinataire en ligne → livraison immédiate `FROM:` ; hors ligne → insertion dans la table `MESSAGE` pour livraison différée. Accusé `PRIVATE_SENT:` dans les deux cas |
| `ADMIN_START:<id>` / `ADMIN_STOP:<id>` | Démarre/arrête un salon (contrôle du rôle ADMIN) ; l'arrêt éjecte les membres (`SERVER_STOPPED:`) |
| `ADMIN_BROADCAST:<contenu>` | Annonce globale (contrôle du rôle ADMIN) |

### Serveur → Client

| Message | Signification |
|---|---|
| `OK:<texte>:<ROLE>` | Enregistrement accepté (rôle USER ou ADMIN) |
| `ONLINE_USERS:<u1,u2,…>` | Liste complète des connectés — diffusée à chaque (dé)connexion |
| `JOINED:<serverId>:<nom>` / `LEFT_SERVER` | Entrée/sortie de salon |
| `FROM_SERVER:<serverId>:<exp>:<contenu>` | Message de salon (payload chiffré `ENC\|…`, déchiffré côté client) |
| `FROM:<exp>:<payload>` | Message privé reçu (payload chiffré, voir §5) |
| `PRIVATE_SENT:<dest>:<contenu>` | Accusé d'envoi privé |
| `SERVER_BADGE:<serverId>` | Notification « message non lu » sur un salon |
| `SERVER_STOPPED:<serverId>` | Salon arrêté par un admin |
| `ADMIN_BROADCAST:<exp>:<contenu>` | Annonce globale |
| `ADMIN_OK:<texte>` / `ERROR:<texte>` | Résultat d'action / erreur |

Format du payload privé : `cléAESchiffréeRSA|IV_hex|ciphertext_base64`.
Format du payload salon : `ENC|IV_hex|ciphertext_base64|user1=cléEnv1,user2=cléEnv2,…`
(une clé AES aléatoire par message, enveloppée RSA-OAEP pour chaque membre).

---

## 5. Sécurité et cryptographie

### 5.1 Algorithmes et paramètres exacts

| Usage | Implémentation | Paramètres |
|---|---|---|
| Hash mot de passe | `serveur.security.PasswordHasher` | BCrypt, coût **12** |
| Dérivation clé de session | `serveur.security.SessionKeyDeriver` | `PBKDF2WithHmacSHA256`, **65 536 itérations**, clé 256 bits, sel = `username + "_chatsecurise_salt"` (déterministe par utilisateur) |
| Chiffrement des messages | `client.crypto.AESUtil` / `serveur.security.AESManager` | `AES/GCM/NoPadding`, clé 256 bits, nonce 12 octets `SecureRandom` (transmis en hexadécimal), tag d'authentification 128 bits — toute altération fait échouer le déchiffrement |
| Échange de clé | `serveur.security.RSAKeyManager` | RSA-2048, `RSA/ECB/OAEPWithSHA-256AndMGF1Padding` |
| Chiffrement de groupe (salons) | `client.crypto.RoomCipher` | Clé AES-256 aléatoire par message, enveloppée RSA-OAEP pour chaque membre |
| Persistance de la clé privée | `serveur.security.KeyVault` | PKCS#8 Base64 chiffré AES-256-GCM avec la clé de session PBKDF2 |
| Signature | `client.crypto.SignatureUtil` | `SHA256withRSA` (utilitaire disponible ; non branché sur le flux d'envoi) |

### 5.2 Authentification (`serveur.service.AuthService`)

- **Inscription** : unicité username + email, hash BCrypt, génération d'une paire
  RSA-2048 dont la clé publique est stockée en base (`UTILISATEUR.public_key_rsa`).
- **Connexion** : vérification BCrypt ; compteur `failed_login_attempts` ;
  **verrouillage du compte 15 minutes après 5 échecs** (`account_locked_until`) ;
  réinitialisation du compteur et mise à jour de `last_login` en cas de succès ;
  rejet des comptes désactivés (`is_active = false`).

### 5.3 Cycle de vie des clés

À chaque login (`LoginFrame` → `serveur.security.KeyVault`) :

1. La clé AES de session est **dérivée du mot de passe** (PBKDF2) — identique
   d'une session à l'autre, ce qui permet de relire ses propres messages chiffrés.
2. `KeyVault.loadOrCreate` **recharge la paire RSA persistante** : la clé privée
   stockée dans `UTILISATEUR.encrypted_private_key` (chiffrée AES-256-GCM avec la
   clé de session) est déchiffrée, puis validée par un aller-retour
   chiffrement/déchiffrement contre la clé publique. La paire est donc **stable
   entre les connexions**. Une nouvelle paire n'est générée (et persistée) que si
   aucune n'existe ou si le déchiffrement échoue (mot de passe changé, clé corrompue).
3. À l'inscription, `AuthService.register` persiste immédiatement la paire de la
   même façon — le premier login réutilise donc la paire créée à l'inscription.

| Clé | Stockage | Durée de vie |
|---|---|---|
| Clé publique RSA | `UTILISATEUR.public_key_rsa` (Base64, X.509) | Persistante, stable |
| Clé privée RSA | `UTILISATEUR.encrypted_private_key` + `private_key_iv` (PKCS#8 chiffré AES par la clé de session) ; en clair uniquement dans `Session` (mémoire client) | Persistante ; déchiffrable uniquement avec le mot de passe |
| Clé AES de session | `Session` (mémoire client) | Session ; re-dérivable (déterministe) |
| Clé AES de message de salon | Aléatoire par message, enveloppée RSA-OAEP par membre dans le payload | Un message |
| Messages privés chiffrés | Table `MESSAGE` | Jusqu'à livraison (`is_read`) |

La base ne voit jamais de clé privée en clair ; sans le mot de passe (jamais
stocké), `encrypted_private_key` est indéchiffrable.

### 5.4 Flux d'un message privé (Alice → Bob)

1. Alice chiffre le texte : `AESUtil.encrypt(texte, cléSession_Alice, IV)` → ciphertext Base64.
2. Alice chiffre sa clé AES avec la clé publique RSA de Bob (lue en base) :
   `RSAKeyManager.encryptWithPublicKey(...)`.
3. Envoi : `TO:bob:alice:<cléChiffrée>|<IV_hex>|<ciphertext>`.
4. Le serveur relaie (Bob en ligne) ou stocke dans `MESSAGE` (Bob hors ligne).
   **Le serveur ne peut pas lire le contenu** — il ne détient ni la clé privée
   de Bob ni la clé de session d'Alice.
5. Bob déchiffre la clé AES avec sa clé privée, puis le message avec cette clé.

### 5.5 Flux d'un message de salon (`client.crypto.RoomCipher`)

1. L'expéditeur génère une clé AES-256 **aléatoire pour ce message** (jamais sa
   clé de session : la partager donnerait accès à ses messages privés).
2. Le contenu est chiffré en AES-256-GCM avec cette clé et un nonce aléatoire.
3. La liste des destinataires est constituée côté client : membres du salon
   (`ChatServerService.findMembers`) + administrateurs actifs (qui contournent
   le contrôle d'accès côté serveur) + l'expéditeur lui-même (nécessaire pour
   relire l'historique rejoué au `JOIN_SERVER`). Les clés publiques invalides
   (ex. placeholder du compte admin initial) sont ignorées.
4. La clé AES est enveloppée en RSA-2048 OAEP pour chaque destinataire ;
   le payload `ENC|IV|ciphertext|user1=cléEnv1,…` part via `SERVER_MESSAGE:`.
5. Le serveur relaie et historise le payload **tel quel** — il ne peut pas le
   déchiffrer. Chaque destinataire retrouve son entrée, désenveloppe la clé AES
   avec sa clé privée et déchiffre le contenu.
6. Si le chiffrement échoue, **rien n'est envoyé** (pas de repli en clair pour
   les salons, contrairement au repli `PLAIN:` des messages privés).

Sémantique d'accès : un utilisateur ajouté au salon **après** l'envoi d'un
message n'a pas de clé enveloppée pour ce message et ne peut donc pas le lire
(il voit `[message chiffre indechiffrable]` lors du rejeu d'historique).

---

## 6. Base de données

Schéma idempotent : [`sql/crebase.sql`](../sql/crebase.sql) (`CREATE TABLE IF NOT EXISTS`,
migrations conditionnelles, ré-exécutable sans perte). Base par défaut : `secure_chat`.

### Tables

**UTILISATEUR** — comptes
`user_id` SERIAL PK · `username` VARCHAR(50) UNIQUE · `email` VARCHAR(100) UNIQUE ·
`password_hash` VARCHAR(255) (BCrypt) · `public_key_rsa` TEXT ·
`encrypted_private_key` TEXT (clé privée PKCS#8 chiffrée AES par la clé de session) ·
`private_key_iv` VARCHAR(64) ·
`role` VARCHAR(20) CHECK ∈ {USER, ADMIN} · `current_server_id` FK→CHAT_SERVER (ON DELETE SET NULL) ·
`profile_picture_path` TEXT · `is_active` BOOLEAN · `created_at`, `last_login`,
`last_password_change` TIMESTAMP · `failed_login_attempts` INT ≥ 0 · `account_locked_until` TIMESTAMP

**CHAT_SERVER** — salons
`server_id` SERIAL PK · `name` VARCHAR(80) UNIQUE · `description` TEXT ·
`host` VARCHAR(120) · `port` INT · `is_running` BOOLEAN · `created_at`, `updated_at`

**USER_SERVER_ACCESS** — droits d'accès aux salons
PK composite (`user_id`, `server_id`), FK ON DELETE CASCADE, `granted_at`

**MESSAGE** — messages privés chiffrés (livraison différée)
`message_id` SERIAL PK · `sender_id`, `receiver_id` FK→UTILISATEUR (CASCADE, CHECK sender ≠ receiver) ·
`encrypted_content` TEXT · `iv` VARCHAR(255) · `signature` VARCHAR(512) ·
`created_at` · `is_read` · `deleted_by_sender` / `deleted_by_receiver`

**SESSION_KEY** — clés AES chiffrées (prévu, expiration 1 h par défaut)
`key_id` SERIAL PK · `user_id` FK · `encrypted_aes_key` TEXT · `created_at` · `expires_at`

### Vues et index

- `vw_conversations` — dernière activité par paire d'interlocuteurs.
- `vw_unread_messages` — messages non lus, non supprimés côté destinataire.
- 13 index couvrant les recherches par username/email/rôle, les messages par
  expéditeur/destinataire/date, et l'index composite
  `(sender_id, receiver_id, created_at DESC)` pour les fils de conversation.

### Données initiales

- 3 salons : *General*, *Support*, *Administration*.
- Compte administrateur `admin` / `admin123` (hash BCrypt en dur) — **à changer
  après la première connexion**.

---

## 7. Configuration, build et déploiement

### Configuration

Fichier [`src/resources/database.properties`](../src/resources/database.properties),
chaque clé étant **surchargée par une variable d'environnement** (prioritaire) :

| Propriété | Variable env. | Rôle | Défaut |
|---|---|---|---|
| `db.url` | `DB_URL` | URL JDBC PostgreSQL | `jdbc:postgresql://localhost:5432/secure_chat` |
| `db.username` / `db.password` | `DB_USERNAME` / `DB_PASSWORD` | Identifiants DB | `postgres` / `CHANGE_ME` |
| `server.host` / `server.port` | `SERVER_HOST` / `SERVER_PORT` | Bind du serveur TCP | `127.0.0.1:5000` |
| `client.connect.host` / `.port` | — | Cible du client | `127.0.0.1:5000` |
| `app.accent` | — | Couleur d'accent UI (hex RGB) | `d6a24a` |

Résolution du fichier par `DatabaseConnection.loadProperties()` :
`src/resources/` → `src/main/resources/` → classpath → variables d'environnement seules.

### Build et lancement

```bash
mvn clean compile
mvn exec:java -Dexec.mainClass="main.MainServer"   # serveur
mvn exec:java -Dexec.mainClass="main.MainClient"   # client (un par utilisateur)
```

Prérequis : JDK 21+, Maven 3.8+, PostgreSQL 13+ avec le schéma chargé :

```bash
createdb secure_chat
psql -U postgres -d secure_chat -f sql/crebase.sql
```

### Tests

`src/tests/` contient quatre classes exécutables (méthode `main`, pas de JUnit) :

| Classe | Vérifie |
|---|---|
| `DatabaseTest` | Connexion + présence des tables/colonnes/contraintes (à lancer en premier) |
| `CryptoTest` | AES-256-GCM avec nonce, RSA (chiffrement d'une clé AES), signature |
| `RoomCryptoTest` | Chiffrement de groupe des salons : N membres, non-membre rejeté, payload altéré (sans DB) |
| `AuthTest` | Inscription + login BCrypt via `AuthService` |
| `MessageTest` | Cycle d'un message chiffré |

```bash
mvn exec:java -Dexec.mainClass="tests.DatabaseTest"
```

### Docker

`docker-compose.yml` définit deux services : `app` (port 5000, config par
variables `DB_*`) et `db` (postgres:16, schéma auto-chargé via
`docker-entrypoint-initdb.d`, volume `pgdata`).

⚠️ Le `Dockerfile` actuel est **obsolète** : il copie les sources `.java` sans
les compiler et lance `serveur.server.ChatServer` au lieu de `main.MainServer`.
Seul le service `db` du compose est utilisable en l'état ; le serveur se lance
depuis Maven (voir ci-dessus).

---

## 8. Limitations connues et pistes d'amélioration

> Résolu depuis : les messages de salon sont désormais chiffrés de bout en bout
> (`RoomCipher`, §5.5), la paire RSA est stable entre les connexions
> (`KeyVault`, §5.3) — les messages hors-ligne restent donc déchiffrables —
> et le chiffrement est passé de AES-CBC à **AES-GCM** (authentifié) : un
> contenu altéré est rejeté au déchiffrement au lieu d'être garblé en silence.
> Migration : les données chiffrées avant le passage à GCM ne sont plus
> déchiffrables — `KeyVault` régénère automatiquement la paire RSA, mais les
> messages hors-ligne antérieurs stockés en base s'afficheront comme
> indéchiffrables.

1. **Transport non chiffré** — le protocole TCP est en clair ; les commandes et
   la présence sont lisibles sur le réseau (les contenus des messages, eux, sont
   chiffrés). Piste : TLS (`SSLServerSocket`) ou chiffrement de canal.
2. **Le client accède directement à la base** — l'authentification et la lecture
   des clés publiques se font par JDBC depuis le client, ce qui expose les
   identifiants DB à tous les postes. Piste : faire passer auth et annuaire de
   clés par le protocole socket (les DTO `commun.dto` et enums `commun.protocol`
   existent déjà à cet effet).
3. **Annuaire de clés non authentifié** — les clés publiques sont lues en base
   sans certification ; un attaquant avec accès DB peut substituer une clé
   publique (attaque de l'homme du milieu sur l'enveloppement RSA). Piste :
   empreintes de clés vérifiables ou signature de l'annuaire.
4. **Sel PBKDF2 prévisible** — dérivé du username avec un suffixe constant ;
   un sel aléatoire stocké en base serait préférable.
5. **Authenticité de l'expéditeur non prouvée** — AES-GCM garantit désormais
   l'**intégrité** des contenus (tout payload altéré est rejeté), mais pas
   l'**identité** de l'expéditeur : le champ expéditeur du protocole (`TO:`,
   `FROM_SERVER:`) n'est pas signé, et n'importe quel détenteur d'une clé
   publique peut chiffrer « au nom de » quelqu'un. `SignatureUtil`
   (SHA256withRSA) et la colonne `MESSAGE.signature` existent mais ne sont pas
   branchés sur le flux d'envoi. Piste : signer chaque payload avec la clé
   privée de l'expéditeur et vérifier à la réception.
6. **Historique des salons volatil** — conservé (chiffré) en mémoire serveur
   uniquement, perdu à chaque redémarrage.
7. **Membres ajoutés a posteriori** — un utilisateur qui rejoint un salon ne
   peut pas déchiffrer les messages envoyés avant son ajout (aucune clé
   enveloppée pour lui) ; il voit `[message chiffre indechiffrable]` dans le
   rejeu d'historique. C'est un choix de sécurité, pas un bug.
8. **Pas d'authentification du socket** — `REGISTER:<username>` est accepté sans
   preuve d'identité ; un client peut s'enregistrer sous n'importe quel nom et
   recevoir les payloads d'autrui (sans pouvoir les déchiffrer, faute de clé privée).
9. **Un seul salon actif par client** — `currentServerId` est unique ; pas de
   multi-fenêtrage de salons.
10. **Changement de mot de passe** — la clé privée stockée étant chiffrée par la
    clé dérivée du mot de passe, un changement de mot de passe doit re-chiffrer
    `encrypted_private_key` (sinon `KeyVault` régénérera une paire et les anciens
    messages redeviendront illisibles). Aucun écran de changement de mot de passe
    n'existe encore.
