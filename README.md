# Chat Sécurisé — Relay

Application de messagerie instantanée chiffrée avec interface moderne (Swing + FlatLaf).
Projet réalisé dans le cadre du module **Sécurité des Systèmes d'Information**.

> 📘 Documentation technique complète : [`docs/documentation-technique.md`](docs/documentation-technique.md)

---

## Architecture du projet

```
src/
├── client/
│   ├── controller/       # Contrôleurs MVC côté client
│   │   ├── LoginController.java
│   │   ├── RegisterController.java
│   │   └── ProfileController.java
│   ├── crypto/           # Primitives cryptographiques
│   │   ├── AESUtil.java          # Chiffrement AES-256-GCM (authentifié)
│   │   ├── RSAUtil.java          # Chiffrement RSA-2048
│   │   ├── SignatureUtil.java    # Signature numérique RSA
│   │   └── KeyGeneratorUtil.java # Génération de clés
│   ├── network/          # Communication réseau
│   │   └── ClientSocket.java     # Socket client TCP
│   ├── service/          # Services métier client
│   │   ├── AuthService.java
│   │   └── MessageService.java
│   ├── styles/           # Thème et composants graphiques
│   │   ├── Theme.java            # Palette, polices, factory de composants
│   │   └── Components.java       # Composants réutilisables (avatars, bulles, …)
│   ├── util/             # Utilitaires
│   │   ├── Session.java          # Session utilisateur (singleton)
│   │   └── Constants.java
│   └── view/             # Interfaces graphiques (Swing)
│       ├── LoginFrame.java
│       ├── RegisterFrame.java
│       ├── ChatFrame.java        # Fenêtre principale (layout 4 colonnes)
│       └── ProfileFrame.java
├── commun/
│   ├── model/            # Modèles de données partagés
│   │   ├── Utilisateur.java
│   │   ├── ChatServerInfo.java
│   │   └── Message.java
│   ├── dto/              # Objets de transfert
│   │   └── MessageResponse.java
│   └── exception/
│       └── AuthenticationException.java
├── serveur/
│   ├── dao/              # Accès aux données (JDBC/PostgreSQL)
│   │   ├── DatabaseConnection.java  # Connexion DB (singleton)
│   │   ├── UserDAO.java
│   │   ├── ChatServerDAO.java
│   │   ├── MessageDAO.java
│   │   └── SessionKeyDAO.java
│   ├── repository/       # Couche repository
│   │   ├── UserRepository.java
│   │   └── ChatServerRepository.java
│   ├── security/         # Cryptographie côté serveur
│   │   ├── RSAKeyManager.java     # Stockage et utilisation des clés RSA
│   │   ├── AESManager.java        # Chiffrement/déchiffrement AES
│   │   └── SessionKeyDeriver.java # Dérivation de clé de session
│   ├── server/           # Serveur TCP multithread
│   │   ├── ServerSocketHandler.java  # Accepte les connexions
│   │   ├── ClientHandler.java        # Gère un client connecté
│   │   └── OnlineUsersManager.java   # Utilisateurs en ligne
│   ├── service/          # Services métier serveur
│   │   ├── UserService.java
│   │   ├── ChatServerService.java
│   │   ├── MessageService.java
│   │   └── CryptoService.java
│   └── util/             # Utilitaires
│       ├── LoggerUtil.java
│       └── Constants.java
├── main/
│   ├── MainClient.java   # Point d'entrée client
│   └── MainServer.java   # Point d'entrée serveur
└── resources/
    └── database.properties  # Configuration (DB, serveur, accent)
```

---

## Flux cryptographique

### 1. Connexion (LoginFrame)

```
┌──────────┐     ┌──────────────┐     ┌──────────┐
│  Client  │     │   Serveur    │     │ PostgreSQL│
└────┬─────┘     └──────┬───────┘     └────┬─────┘
     │                  │                  │
     │  login(user,pwd) │                  │
     │─────────────────►│  SELECT + BCrypt │
     │                  │─────────────────►│
     │                  │◄─────────────────│
     │  Utilisateur      │                  │
     │◄─────────────────│                  │
     │                   │                  │
     │  SessionKeyDeriver.derive(password, username)
     │  → Clé AES-256 déterministe (PBKDF2)  │
     │                   │                  │
     │  RSAKeyManager.generateKeyPair()      │
     │  → Paire RSA-2048 (publique + privée) │
     │                   │                  │
     │  Clé publique stockée en DB           │
     │  Clé privée en session mémoire        │
     │                   │                  │
```

**Étape 1** — Le mot de passe est vérifié via BCrypt contre le hash stocké en base.
**Étape 2** — Une clé AES-256 est dérivée du mot de passe (`SessionKeyDeriver`, PBKDF2). Cette clé est **déterministe** : même mot de passe = même clé.
**Étape 3** — `KeyVault` recharge la paire RSA-2048 de l'utilisateur : la clé privée stockée en base (`encrypted_private_key`, chiffrée AES avec la clé de session) est déchiffrée et placée en mémoire. Si aucune paire n'est stockée (ou indéchiffrable), une nouvelle est générée et persistée — clé publique dans `public_key_rsa`, clé privée chiffrée par la clé de session.

### 2. Envoi d'un message privé (DM)

```
┌──────────┐          ┌──────────┐          ┌──────────┐
│  Alice   │          │ Serveur  │          │   Bob    │
└────┬─────┘          └────┬─────┘          └────┬─────┘
     │                     │                     │
     │ 1. AESUtil.encrypt(texte, cléAES_Alice, IV)
     │    → ciphertext (AES-256-GCM)             │
     │                     │                     │
     │ 2. RSAKeyManager.encryptWithPublicKey(    │
     │       cléAES_Alice, cléPublique_Bob)      │
     │    → encryptedKey (RSA-2048 OAEP)         │
     │                     │                     │
     │ 3. TO:bob:alice:encryptedKey|IV|ciphertext│
     │────────────────────►│                     │
     │                     │ 4. Si Bob en ligne : │
     │                     │    livraison directe │
     │                     │────────────────────►│
     │                     │ 5. Si Bob hors ligne:│
     │                     │    stockage en DB    │
     │                     │    (MESSAGE table)   │
     │                     │                     │
     │                     │          6. Bob reçoit
     │                     │         7. RSAKeyManager.decryptWithPrivateKey(
     │                     │               encryptedKey, cléPrivée_Bob)
     │                     │            → cléAES_Alice
     │                     │         8. AESUtil.decrypt(ciphertext, cléAES_Alice, IV)
     │                     │            → texte clair
```

**Étape 1** — Alice chiffre son message avec sa clé de session en AES-256-GCM et un nonce aléatoire (le tag d'authentification garantit l'intégrité : tout payload altéré est rejeté au déchiffrement).
**Étape 2** — Alice chiffre sa clé AES avec la clé publique RSA de Bob (récupérée depuis la base de données).
**Étape 3** — Le payload `encryptedKey|IV|ciphertext` est envoyé au serveur.
**Étape 4-5** — Le serveur livre le message immédiatement si Bob est connecté, sinon le stocke en base pour livraison différée.
**Étape 6-8** — Bob déchiffre la clé AES avec sa clé privée RSA, puis déchiffre le message avec cette clé AES.

### 3. Messages en salon (Room)

Les messages en salon sont chiffrés par `RoomCipher` (chiffrement de groupe hybride) :

1. Une clé AES-256 **aléatoire** est générée pour **chaque message** (jamais la clé de
   session personnelle, qui protégerait aussi les messages privés de l'expéditeur).
2. Le contenu est chiffré en AES-256-GCM avec cette clé et un nonce aléatoire
   (intégrité garantie par le tag d'authentification).
3. La clé AES est enveloppée en RSA-2048 OAEP pour **chaque membre** du salon
   (accès `USER_SERVER_ACCESS` + administrateurs), expéditeur inclus.
4. Le payload `ENC|IV|ciphertext|user1=cléEnv1,user2=cléEnv2,…` transite via
   `SERVER_MESSAGE:` ; le serveur le relaie et l'historise **tel quel** (opaque).
5. Chaque destinataire retrouve son entrée, déchiffre la clé AES avec sa clé
   privée RSA, puis le message. Un utilisateur ajouté au salon **après** l'envoi
   ne peut pas lire les messages antérieurs (pas de clé enveloppée pour lui).

### 4. Persistance des clés

| Clé | Stockage | Durée de vie |
|---|---|---|
| Clé publique RSA | `UTILISATEUR.public_key_rsa` (Base64) | Persistante (stable entre les connexions) |
| Clé privée RSA | `UTILISATEUR.encrypted_private_key` (chiffrée AES avec la clé de session) + `Session.privateKey` (mémoire) | Persistante ; déchiffrable uniquement avec le mot de passe |
| Clé AES session | `Session.sessionKey` (mémoire) | Session (dérivée du mot de passe, déterministe) |
| Clé AES de message salon | Aléatoire, enveloppée RSA par membre dans le payload | Un seul message |
| Messages chiffrés | `MESSAGE` table | Persistant (jusqu'à livraison) |

> **Stabilité des clés RSA** — à la connexion, `KeyVault` recharge la paire RSA
> stockée (clé privée déchiffrée avec la clé de session PBKDF2) au lieu d'en
> régénérer une. Les messages hors-ligne et l'historique de salon restent donc
> déchiffrables d'une session à l'autre. Une nouvelle paire n'est générée que si
> aucune n'est stockée ou si elle est indéchiffrable (mot de passe changé).

### 5. Résumé des algorithmes

| Usage | Algorithme | Taille de clé | Mode |
|---|---|---|---|
| Chiffrement message | AES | 256 bits | GCM, nonce aléatoire 96 bits, tag d'authentification 128 bits |
| Échange de clé | RSA | 2048 bits | OAEP avec SHA-256 et MGF1 |
| Hash mot de passe | BCrypt | — | 12 rounds |
| Dérivation clé session | PBKDF2 (SessionKeyDeriver) | 256 bits | — |

---

## Protocole réseau (socket TCP)

Communication en lignes de texte UTF-8 (`\n`), une commande par ligne.

### Client → Serveur

| Commande | Description |
|---|---|
| `REGISTER:<username>` | S'identifie auprès du serveur (déclenche la diffusion de présence) |
| `JOIN_SERVER:<serverId>` | Rejoint un salon |
| `LEAVE_SERVER` | Quitte le salon courant |
| `SERVER_MESSAGE:<contenu>` | Envoie un message dans le salon courant (`contenu` = payload chiffré `ENC\|IV\|ciphertext\|clésEnveloppées`) |
| `TO:<dest>:<exp>:<payload>` | Message privé (`payload` = `cléAESchiffrée\|IV\|ciphertext`) |
| `ADMIN_START:<serverId>` / `ADMIN_STOP:<serverId>` | Démarre / arrête un salon (admin) |
| `ADMIN_BROADCAST:<contenu>` | Annonce globale (admin) |

### Serveur → Client

| Message | Description |
|---|---|
| `OK:<texte>` | Confirmation de connexion |
| `ONLINE_USERS:<u1,u2,…>` | **Liste des utilisateurs en ligne** — diffusée à chaque (dé)connexion |
| `JOINED:<serverId>:<nom>` | Salon rejoint |
| `LEFT_SERVER` | Salon quitté |
| `FROM_SERVER:<serverId>:<exp>:<contenu>` | Message de salon (payload chiffré, déchiffré côté client) |
| `FROM:<exp>:<payload>` | Message privé reçu |
| `PRIVATE_SENT:<dest>:<contenu>` | Accusé d'envoi privé |
| `SERVER_BADGE:<serverId>` | Notification de message non lu |
| `SERVER_STOPPED:<serverId>` | Salon arrêté par un admin |
| `ADMIN_BROADCAST:<exp>:<contenu>` | Annonce globale |
| `ADMIN_OK:<texte>` / `ERROR:<texte>` | Résultat d'action / erreur |

> **Présence** — `OnlineUsersManager` conserve la table des clients connectés côté serveur.
> À chaque `REGISTER` et à chaque déconnexion, `broadcastPresence()` envoie `ONLINE_USERS:` à
> tous les clients, qui mettent à jour le panneau membres en temps réel.

### Flux de présence

```
┌────────┐            ┌──────────┐            ┌────────┐
│ Alice  │            │ Serveur  │            │  Bob   │
└───┬────┘            └────┬─────┘            └───┬────┘
    │  REGISTER:alice      │                      │
    │─────────────────────►│ register(alice)      │
    │  ONLINE_USERS:alice   │                      │
    │◄─────────────────────│ broadcastPresence()  │
    │                      │                      │
    │                      │    REGISTER:bob      │
    │                      │◄─────────────────────│ register(bob)
    │  ONLINE_USERS:alice,bob  (diffusé à tous)    │
    │◄─────────────────────┼─────────────────────►│
    │                      │                      │
    │                      │   (Bob se déconnecte)│
    │                      │◄───────╳─────────────│ unregister(bob)
    │  ONLINE_USERS:alice   (diffusé à tous)       │
    │◄─────────────────────│ broadcastPresence()  │
```

Chaque client tient à jour un ensemble `onlineUsernames` à partir de ces messages et
répartit les membres entre **En ligne** et **Hors ligne** dans le panneau de droite.

---

## Interface utilisateur

Layout 4 colonnes inspiré de Discord :

```
┌────────┬───────────┬──────────────────┬──────────┐
│ Rail   │  Sidebar  │   Chat principal │ Membres  │
│ 68px   │  248px    │   flexible       │ 216px    │
├────────┼───────────┼──────────────────┼──────────┤
│ Icônes │ SALONS    │ # salon          │ EN LIGNE │
│ serveur│  #general │  [avatar] 09:42  │  Alice   │
│  RL ●  │  #design  │   Auteur         │  ADMIN   │
│  DV    │           │   Message...     │  Bob     │
│  CS    │ CONV.     │                  │          │
│  MU    │ PRIVÉES   │ ┌──────────────┐ │ HORS L.  │
│  ───   │  ● Alice  │ │ +  Message   │ │  Charlie │
│  [+]   │  ● Bob    │ └──────────────┘ │          │
│        │           │                  │          │
│        │ [Vous]    │                  │          │
│        │ En ligne ⚙│                  │          │
└────────┴───────────┴──────────────────┴──────────┘
```

### Palette de couleurs

| Rôle | Valeur |
|---|---|
| Accent (configurable) | `#d6a24a` (or chaud) |
| Fond rail | `#17191f` |
| Fond sidebar | `#1d2027` |
| Fond principal | `#22252c` |
| Fond saisie | `#2a2e37` |
| Texte principal | `#e7e8ea` |
| En ligne | `#5fb98a` |

L'accent est configurable via `database.properties` → `app.accent`.

### Rendu des messages

- **Vos messages** sont alignés à droite (avatar à droite, texte cadré à droite) ; **ceux des
  autres** à gauche — le même comportement dans les salons et les conversations privées.
- Les messages consécutifs d'un même auteur sont **groupés** (avatar + auteur + heure une seule
  fois, puis heure en gouttière pour les lignes suivantes).
- Les **avatars** sont circulaires : photo de profil si disponible, sinon initiale sur dégradé.
- Le bouton **😊** ouvre un sélecteur d'emojis ; seuls les emojis effectivement rendus par la
  police du système sont proposés (test de rastérisation, pas de cases vides).
- L'en-tête utilise `#` pour un salon et `@` pour une conversation privée.

---

## Base de données

Modèle conceptuel complet (5 tables) :

![MCD — Chat Sécurisé](docs/mcd.png)

> Détail textuel des entités, contraintes et cardinalités : [`docs/mcd-chat-securise.txt`](docs/mcd-chat-securise.txt).

### Tables principales

**UTILISATEUR** — Comptes utilisateurs
| Colonne | Type | Description |
|---|---|---|
| user_id | SERIAL PK | Identifiant |
| username | VARCHAR(50) UNIQUE | Nom d'utilisateur |
| email | VARCHAR(100) UNIQUE | Adresse email |
| password_hash | VARCHAR(255) | Hash BCrypt |
| public_key_rsa | TEXT | Clé publique RSA (Base64) |
| encrypted_private_key | TEXT | Clé privée RSA chiffrée (AES, clé de session) |
| private_key_iv | VARCHAR(64) | IV du chiffrement de la clé privée |
| role | VARCHAR(20) | USER ou ADMIN |
| is_active | BOOLEAN | Compte actif |

**CHAT_SERVER** — Salons de discussion
| Colonne | Type | Description |
|---|---|---|
| server_id | SERIAL PK | Identifiant |
| name | VARCHAR(100) | Nom du salon |
| description | TEXT | Description |
| is_running | BOOLEAN | Salon actif |

**USER_SERVER_ACCESS** — Accès des utilisateurs aux salons
| Colonne | Type | Description |
|---|---|---|
| user_id | INT FK | Référence UTILISATEUR |
| server_id | INT FK | Référence CHAT_SERVER |

**MESSAGE** — Messages privés chiffrés
| Colonne | Type | Description |
|---|---|---|
| message_id | SERIAL PK | Identifiant |
| sender_id | INT FK | Expéditeur |
| receiver_id | INT FK | Destinataire |
| encrypted_content | TEXT | Contenu chiffré |
| iv | VARCHAR(64) | Vecteur d'initialisation |
| is_read | BOOLEAN | Message lu |

---

## Technologies

- **Java 21**
- **Swing** + **FlatLaf 3.5.4** (Look & Feel moderne)
- **Maven** (gestion de dépendances)
- **PostgreSQL** 15+ (stockage)
- **JDBC** (accès base de données)
- **JCA** (Java Cryptography Architecture)
- **BCrypt** (hashage mots de passe)

---

## Installation

### 1. Prérequis

- JDK 21 ou supérieur
- Maven 3.8+
- PostgreSQL 15+

```bash
java -version
mvn -version
psql --version
```

### 2. Base de données

```sql
CREATE DATABASE chat_secure;
```

```bash
psql -U postgres -d chat_secure -f sql/crebase.sql
```

### 3. Configuration

Modifier `src/resources/database.properties` :

```properties
db.url=jdbc:postgresql://localhost:5432/chat_secure
db.username=postgres
db.password=votreMotDePasse
server.host=127.0.0.1
server.port=5000
client.connect.host=127.0.0.1
client.connect.port=5000
app.accent=d6a24a
```

### 4. Compilation

```bash
mvn clean compile
```

### 5. Lancement

**Serveur :**
```bash
mvn exec:java -Dexec.mainClass="main.MainServer"
```

**Client :**
```bash
mvn exec:java -Dexec.mainClass="main.MainClient"
```

---

## Fonctionnalités

- Authentification sécurisée (BCrypt)
- Chiffrement de bout en bout des messages privés (AES-256 + RSA-2048)
- Chiffrement de bout en bout des salons (clé AES par message, enveloppée RSA pour chaque membre)
- Paire RSA stable entre les connexions (clé privée stockée chiffrée par la clé dérivée du mot de passe)
- Salons de discussion multi-utilisateurs
- Gestion des accès utilisateurs par salon
- CRUD des salons (administrateur)
- Interface 4 colonnes avec rail de serveurs, sidebar, chat, panneau membres
- Présence en temps réel (panneau membres **En ligne / Hors ligne** synchronisé via le protocole `ONLINE_USERS`)
- Alignement des messages façon messagerie : les vôtres à **droite**, ceux des autres à **gauche**
- Sélecteur d'emojis dans le champ de saisie (filtré selon les glyphes réellement disponibles)
- Avatars circulaires (photo de profil ou initiale générée)
- Profils utilisateurs avec photo
- Envoi d'images dans les conversations
- Messages hors-ligne (stockage et livraison différée)
- Thème sombre configurable (accent modifiable) et **logo / icône d'application** générés par le thème

---

## Équipe

Projet réalisé par les étudiants du Master TDSI.

---

## Licence

Projet académique — Université.
