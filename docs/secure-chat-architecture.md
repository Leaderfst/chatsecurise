# Architecture — Chat Sécurisé (Relay)

Document d'architecture **de l'implémentation réelle** (Swing + FlatLaf, PostgreSQL,
sockets TCP). Pour le flux cryptographique détaillé, le protocole réseau et le MCD,
voir le [`README.md`](../README.md) et [`docs/mcd-chat-securise.txt`](mcd-chat-securise.txt).

---

## 1. Vue d'ensemble

- **Client lourd Swing** stylé avec **FlatLaf** (thème sombre, accent configurable) — pas de JavaFX.
- **Serveur TCP multithread** : un thread par client connecté.
- **PostgreSQL** pour la persistance (comptes, salons, accès, messages hors-ligne, clés).
- **Chiffrement hybride** des messages privés et de salon : AES-256-GCM (authentifié) pour le
  contenu, RSA-2048 (OAEP) pour l'échange de la clé AES ; mots de passe hachés en **BCrypt**.
- Deux points d'entrée : `main.MainServer` et `main.MainClient`.

```
┌──────────────┐      socket TCP       ┌──────────────────┐        JDBC        ┌────────────┐
│  MainClient  │  (lignes de texte)    │    MainServer     │                    │ PostgreSQL │
│  Swing UI    │◄─────────────────────►│ ServerSocketHandler│◄──────────────────►│ secure_chat│
│  ClientSocket│                       │  + ClientHandler   │                    │            │
└──────────────┘                       └──────────────────┘                    └────────────┘
        ▲                                      │
        │ plusieurs clients                    │ OnlineUsersManager (présence, historique salons — en mémoire)
        └──────────────────────────────────────┘
```

---

## 2. Structure réelle du projet

```
src/
├── main/                         # Points d'entrée
│   ├── MainClient.java           # Lance le thème + LoginFrame
│   ├── MainServer.java           # Lance ServerSocketHandler
│   └── ServerSocketHandler.java  # Accepte les connexions, 1 thread/client
│
├── client/                       # Application cliente (Swing)
│   ├── view/                     # Fenêtres
│   │   ├── LoginFrame.java  RegisterFrame.java
│   │   ├── ChatFrame.java        # Fenêtre principale (rail / sidebar / chat / membres)
│   │   └── ProfileFrame.java  ContactFrame.java
│   ├── controller/               # Contrôleurs (login, register, profil, chat)
│   ├── network/                  # ClientSocket, Receiver, Sender
│   ├── crypto/                   # AESUtil, RSAUtil, SignatureUtil, KeyGeneratorUtil
│   ├── service/                  # AuthService, UserService, MessageService (côté client)
│   ├── styles/                   # Theme.java (palette, icône), Components.java (avatars, messages)
│   └── util/                     # Session (singleton), Constants, Validator
│
├── commun/                       # Partagé client ⇄ serveur
│   ├── model/                    # Utilisateur, ChatServerInfo, Message, Profil, Notification
│   ├── dto/                      # Login/Register/Message Request & Response
│   ├── protocol/                 # CommandType, RequestType, ResponseType
│   └── exception/                # Authentication/Crypto/Database Exception
│
├── serveur/                      # Application serveur
│   ├── server/                   # ClientHandler (1/client), OnlineUsersManager (présence + historique)
│   ├── service/                  # UserService, ChatServerService, MessageService, CryptoService, AuthService
│   ├── repository/               # UserRepository, ChatServerRepository, MessageRepository
│   ├── dao/                      # DatabaseConnection, UserDAO, ChatServerDAO, MessageDAO, SessionKeyDAO
│   ├── security/                 # RSAKeyManager, AESManager, SessionKeyDeriver, PasswordHasher
│   └── util/                     # LoggerUtil, Constants
│
├── resources/
│   └── database.properties       # DB, hôte/port serveur, accent UI
└── tests/                        # AuthTest, CryptoTest, DatabaseTest, MessageTest
```

> `serveur.security` et `serveur.*` sont réutilisés côté client (mêmes classes de crypto/clés
> partagées via le classpath) : le client dérive sa clé de session et manipule les clés RSA
> avec ces classes.

---

## 3. Architecture en couches

```
CLIENT                                   SERVEUR
────────────────────────────            ────────────────────────────
view/ (Swing)                            server/ ServerSocketHandler
   │  actions UI                            │  accept() → thread
controller/                                 ▼
   │                                     server/ ClientHandler
network/ ClientSocket ─── socket TCP ───►   │  parse ligne protocole
   │  REGISTER/TO/JOIN…                      ▼
crypto/ AESUtil,RSAUtil                  service/ UserService, ChatServerService…
   │                                        │
util/ Session (clés en mémoire)          repository/ … → dao/ (JDBC) → PostgreSQL
                                            │
                                         server/ OnlineUsersManager (présence, historique salon)
```

- **view → controller → service** : les fenêtres délèguent aux contrôleurs, qui appellent
  les services (auth, utilisateurs, messages).
- **network** : `ClientSocket` envoie/reçoit des lignes de texte ; un thread récepteur pousse
  les lignes entrantes vers `ChatFrame.handleServerLine(...)`.
- **serveur** : `ClientHandler` interprète chaque ligne, appelle les **services**, qui passent
  par **repository → dao** pour PostgreSQL. `OnlineUsersManager` garde l'état volatil
  (clients connectés, historique des salons) **en mémoire**.

---

## 4. Modèle réseau

- `ServerSocketHandler.start()` boucle sur `accept()` et lance un `ClientHandler` (thread) par client.
- `ClientHandler` lit le socket ligne par ligne et dispatche selon le préfixe de commande.
- `OnlineUsersManager` (statique, `ConcurrentHashMap`) mappe *username → ClientHandler* et permet :
  diffusion ciblée (`send`), diffusion salon (`broadcastToServer`), diffusion globale
  (`broadcastAll`), **présence** (`broadcastPresence` → message `ONLINE_USERS:`), et l'historique
  mémoire des messages de salon.

Le protocole (lignes de texte, une commande par ligne) est décrit en détail dans le
[`README.md`](../README.md#protocole-réseau-socket-tcp) : `REGISTER`, `JOIN_SERVER`,
`SERVER_MESSAGE`, `TO:` (privé), `ADMIN_*` côté client ; `OK`, `ONLINE_USERS`, `JOINED`,
`FROM`, `FROM_SERVER`, `PRIVATE_SENT`, `SERVER_BADGE`, `ERROR`… côté serveur.

---

## 5. Cryptographie

| Couche | Classes | Rôle |
|---|---|---|
| Client | `client.crypto.AESUtil` | AES-256-GCM (chiffrement authentifié du message + nonce) |
| Client | `client.crypto.RoomCipher` | Chiffrement de groupe des salons (clé AES par message, enveloppée RSA par membre) |
| Client | `client.crypto.RSAUtil` / `serveur.security.RSAKeyManager` | RSA-2048 OAEP (chiffrement de la clé AES) |
| Client | `client.crypto.SignatureUtil` | Signature RSA SHA-256 |
| Partagé | `serveur.security.SessionKeyDeriver` | Dérivation PBKDF2 de la clé de session (déterministe) |
| Serveur | `serveur.security.PasswordHasher` | BCrypt (12 rounds) |
| Session | `client.util.Session` | Détient en mémoire la clé AES de session et la clé privée RSA |

**Principe** — À la connexion, une clé AES est dérivée du mot de passe (PBKDF2) et une paire RSA
est disponible ; la clé **publique** est persistée en base, la clé **privée** reste en mémoire.
Pour un message privé : le contenu est chiffré en AES, la clé AES est chiffrée avec la clé
publique RSA du destinataire, et le payload `cléAESchiffrée|IV|ciphertext` transite via `TO:`.
Le détail pas-à-pas figure dans le [`README.md`](../README.md#flux-cryptographique).

---

## 6. Composants principaux

| Composant | Fichier | Responsabilité |
|---|---|---|
| Point d'entrée serveur | `main/MainServer.java` | Lit la config, démarre `ServerSocketHandler` |
| Boucle d'acceptation | `main/ServerSocketHandler.java` | `accept()` + un thread `ClientHandler` par client |
| Session client (serveur) | `serveur/server/ClientHandler.java` | Interprète le protocole, appelle les services |
| Présence / temps réel | `serveur/server/OnlineUsersManager.java` | Clients en ligne, diffusion, historique salon |
| Accès DB | `serveur/dao/DatabaseConnection.java` | Connexion JDBC + lecture de `database.properties` |
| Point d'entrée client | `main/MainClient.java` | Installe le thème, ouvre `LoginFrame` |
| UI principale | `client/view/ChatFrame.java` | Layout 4 colonnes, rendu des messages, présence, emojis |
| Thème / icône | `client/styles/Theme.java` | Palette, polices, `appIcon()` (logo), factories |
| Composants UI | `client/styles/Components.java` | Avatars circulaires, groupes de messages |
| Socket client | `client/network/ClientSocket.java` | Envoi/réception des lignes du protocole |
| Session (mémoire) | `client/util/Session.java` | Utilisateur courant + clés cryptographiques |

---

## 7. Configuration

Tout est centralisé dans `src/resources/database.properties` (surchargé par variables
d'environnement) : `db.url` / `db.username` / `db.password`, `server.host` / `server.port`,
`client.connect.host` / `client.connect.port`, et `app.accent` (couleur d'accent de l'UI).

---

## 8. Technologies

- **Java 21**, **Swing** + **FlatLaf 3.5.4**
- **PostgreSQL 15+** via **JDBC**
- **Maven**
- **JCA** (AES/RSA) + **BCrypt** (`at.favre.lib`)
- Sockets TCP en texte (protocole maison ligne par ligne)
