# Architecture Chat Sécurisé Multi-utilisateurs

## 📁 Structure du Projet

```
SecureChat/
├── src/main/java/
│   ├── models/
│   │   ├── User.java           # Modèle utilisateur
│   │   ├── Message.java        # Modèle message
│   │   └── Conversation.java   # Modèle conversation
│   │
│   ├── database/
│   │   ├── DatabaseManager.java    # Connexion + CRUD
│   │   ├── UserDAO.java            # Opérations utilisateurs
│   │   └── MessageDAO.java         # Opérations messages
│   │
│   ├── crypto/
│   │   ├── CryptoManager.java      # Gestion chiffrement AES/RSA
│   │   └── KeyManager.java         # Gestion des clés
│   │
│   ├── network/
│   │   ├── Server.java             # Serveur multi-client
│   │   ├── ClientHandler.java      # Gestion client connecté
│   │   ├── Client.java             # Client TCP
│   │   └── Protocol.java           # Protocole d'échange
│   │
│   ├── service/
│   │   ├── UserService.java        # Logique métier utilisateurs
│   │   ├── MessageService.java     # Logique métier messages
│   │   └── AuthService.java        # Authentification
│   │
│   ├── ui/
│   │   ├── Main.java               # Point d'entrée JavaFX
│   │   ├── LoginWindow.java        # Fenêtre connexion/inscription
│   │   ├── ChatWindow.java         # Fenêtre principale chat
│   │   ├── UserListPanel.java      # Liste des utilisateurs
│   │   └── MessagePanel.java       # Zone messages
│   │
│   └── utils/
│       ├── Logger.java             # Logs
│       └── Constants.java          # Constantes
│
├── src/main/resources/
│   ├── database/
│   │   └── schema.sql              # Schéma BDD
│   ├── styles/
│   │   └── styles.css              # CSS JavaFX
│   └── config/
│       └── app.properties          # Config app
│
└── pom.xml ou build.gradle         # Dépendances
```

---

## 🔧 **Dépendances nécessaires**

```xml
<!-- JDBC -->
<dependency>
    <groupId>mysql</groupId>
    <artifactId>mysql-connector-java</artifactId>
    <version>8.0.33</version>
</dependency>

<!-- JavaFX -->
<dependency>
    <groupId>org.openjfx</groupId>
    <artifactId>javafx-controls</artifactId>
    <version>20.0.1</version>
</dependency>

<!-- Logging -->
<dependency>
    <groupId>org.slf4j</groupId>
    <artifactId>slf4j-api</artifactId>
    <version>2.0.0</version>
</dependency>
```

---

## 💾 **Schéma Base de Données**

```sql
-- Table Utilisateurs
CREATE TABLE users (
    user_id INT PRIMARY KEY AUTO_INCREMENT,
    username VARCHAR(50) UNIQUE NOT NULL,
    email VARCHAR(100) UNIQUE NOT NULL,
    password_hash VARCHAR(255) NOT NULL,  -- Hash bcrypt
    public_key LONGTEXT NOT NULL,         -- Clé publique RSA (Base64)
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    is_active BOOLEAN DEFAULT TRUE
);

-- Table Messages
CREATE TABLE messages (
    message_id INT PRIMARY KEY AUTO_INCREMENT,
    sender_id INT NOT NULL,
    receiver_id INT NOT NULL,
    encrypted_content LONGTEXT NOT NULL,  -- Message chiffré AES
    iv VARCHAR(255) NOT NULL,              -- IV pour CBC
    signature VARCHAR(255) NOT NULL,       -- Signature RSA du sender
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    is_read BOOLEAN DEFAULT FALSE,
    FOREIGN KEY (sender_id) REFERENCES users(user_id),
    FOREIGN KEY (receiver_id) REFERENCES users(user_id)
);

-- Table Clés de Session
CREATE TABLE session_keys (
    key_id INT PRIMARY KEY AUTO_INCREMENT,
    user_id INT NOT NULL,
    encrypted_aes_key LONGTEXT NOT NULL,  -- Clé AES chiffrer avec RSA
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    expires_at TIMESTAMP,
    FOREIGN KEY (user_id) REFERENCES users(user_id)
);

-- Index pour performance
CREATE INDEX idx_sender ON messages(sender_id);
CREATE INDEX idx_receiver ON messages(receiver_id);
CREATE INDEX idx_username ON users(username);
```

---

## 🔐 **Protocole de Chiffrement Hybride**

### **Phase 1 : Échange de clés (Handshake)**
```
1. Client A → Serveur : Demande clé publique RSA de B
2. Serveur → Client A : Clé publique RSA de B
3. Client A génère clé AES 256-bit
4. Client A chiffre AES avec RSA public de B
5. Client A → Serveur : AES_chiffré_RSA_B
```

### **Phase 2 : Échange de messages**
```
1. Client A : Message → Hash SHA-256
2. Client A : Hash signé avec clé privée RSA
3. Client A : Message + IV → Chiffré avec AES (CBC)
4. Client A → Serveur : {Message_chiffré_AES, Signature_RSA, IV}
5. Serveur → Client B : {Message_chiffré_AES, Signature_RSA, IV}
6. Client B : Déchiffre message avec AES
7. Client B : Vérifie signature avec clé publique de A
```

---

## 🏛️ **Architecture Réseau**

```
┌─────────────┐         ┌─────────────┐
│  Client A   │         │  Client B   │
│  (JavaFX)   │         │  (JavaFX)   │
└──────┬──────┘         └──────┬──────┘
       │                       │
       └───────────┬───────────┘
                   │
            ┌──────▼──────┐
            │   Serveur   │
            │ (Multi-port)│
            └──────┬──────┘
                   │
            ┌──────▼──────────┐
            │  PostgreSQL/    │
            │  MySQL (BDD)    │
            └─────────────────┘
```

---

## 🔄 **Flux de Messagerie**

### **Utilisateur A envoie un message à B**

```
1. Interface JavaFX : User A tape message
2. ChatWindow.sendMessage(messageText)
3. MessageService.createMessage(from_A, to_B, text)
4. CryptoManager.encrypt(text) → AES (CBC)
5. CryptoManager.sign(hash) → RSA Privé A
6. Client.sendToServer(encrypted_msg, signature)
7. Serveur reçoit via ClientHandler
8. MessageDAO.saveMessage(encrypted_msg, signature)
9. Serveur envoie notification à Client B
10. Client B reçoit notification
11. Client B affiche "Nouveau message de A"
12. User B clique → MessageService.getMessages(A, B)
13. CryptoManager.decrypt(encrypted_msg) → AES
14. CryptoManager.verify(signature) → RSA Public A
15. Message affiché dans ChatWindow
```

---

## 🔑 **Classes Clés à Implémenter**

### **1. Model - User.java**
```java
public class User {
    private int userId;
    private String username;
    private String email;
    private String passwordHash;
    private String publicKeyRSA;
    private LocalDateTime createdAt;
    private boolean isActive;
    
    // Getters/Setters
}
```

### **2. Model - Message.java**
```java
public class Message {
    private int messageId;
    private int senderId;
    private int receiverId;
    private String encryptedContent;  // Chiffré AES
    private String iv;                 // IV pour CBC
    private String signature;          // Signature RSA
    private LocalDateTime createdAt;
    private boolean isRead;
    
    // Getters/Setters
}
```

### **3. Crypto - CryptoManager.java**
```java
public class CryptoManager {
    // Utilise les classes de votre TP !
    private CryptoAES aesEncryptor;
    private CryptoRSA rsaEncryptor;
    
    public String encryptMessage(String plainText, String aesKey)
    public String decryptMessage(String encryptedText, String aesKey)
    public String signMessage(String message)
    public boolean verifySignature(String message, String signature)
    public KeyPair generateRSAKeyPair()
}
```

### **4. Network - Server.java**
```java
public class Server {
    private ServerSocket serverSocket;
    private ExecutorService threadPool = Executors.newFixedThreadPool(10);
    private Map<Integer, ClientHandler> connectedClients;
    
    public void start(int port)
    public void handleClient(Socket clientSocket)
    public void broadcastMessage(Message message)
    public void shutdown()
}
```

### **5. Network - Client.java**
```java
public class Client {
    private Socket socket;
    private PrintWriter out;
    private BufferedReader in;
    private User currentUser;
    
    public void connect(String host, int port)
    public void sendMessage(Message message)
    public Message receiveMessage()
    public void disconnect()
}
```

### **6. DAO - UserDAO.java**
```java
public class UserDAO {
    public User createUser(String username, String email, String passwordHash, String publicKey)
    public User getUserById(int userId)
    public User getUserByUsername(String username)
    public List<User> getAllUsers()
    public boolean updateUser(User user)
    public boolean deleteUser(int userId)
}
```

### **7. DAO - MessageDAO.java**
```java
public class MessageDAO {
    public Message saveMessage(Message message)
    public List<Message> getConversation(int userId1, int userId2)
    public List<Message> getUnreadMessages(int userId)
    public void markAsRead(int messageId)
    public boolean deleteMessage(int messageId)
}
```

### **8. Service - AuthService.java**
```java
public class AuthService {
    public boolean register(String username, String email, String password)
    public User login(String username, String password)
    public boolean verifyPassword(String plainPassword, String hash)
    public String hashPassword(String password)
    public String generatePublicPrivateKeyPair()
}
```

---

## 🎨 **Interface Utilisateur (JavaFX)**

### **Fenêtre de Connexion**
```
┌──────────────────────────┐
│    SecureChat Login      │
├──────────────────────────┤
│ Username: [________]     │
│ Password: [________]     │
│                          │
│  [Login]  [Register]     │
└──────────────────────────┘
```

### **Fenêtre de Chat Principal**
```
┌──────────────────────────────────────┐
│       SecureChat - [username]        │
├──────────┬──────────────────────────┤
│          │                          │
│ Users    │      Messages            │
│          │                          │
│ UserA    │  UserA: Hello!           │
│ UserB  ◄─┤  You: Hi there!          │
│ UserC    │  UserA: How are you?     │
│          │                          │
│ [Search] │ [Message Input      ]    │
│          │ [        Send      ]     │
└──────────┴──────────────────────────┘
```

---

## 📊 **Timeline Réaliste (10 jours)**

### **Jour 1-2 : Fondations (BDD + Models)**
- [ ] Installer/Configurer MySQL/PostgreSQL
- [ ] Créer schéma BDD
- [ ] Créer classes Model (User, Message)
- [ ] Implémenter DatabaseManager

### **Jour 2-3 : Authentification**
- [ ] Implémenter UserDAO
- [ ] Implémenter AuthService (Login/Register)
- [ ] Hash sécurisé des mots de passe (bcrypt)
- [ ] Générer clés RSA utilisateur

### **Jour 4-5 : Réseau**
- [ ] Implémenter Server (ServerSocket)
- [ ] Implémenter ClientHandler (multi-client)
- [ ] Implémenter Client (Socket)
- [ ] Protocole d'échange (serialization)

### **Jour 5-6 : Cryptographie**
- [ ] Implémenter CryptoManager
- [ ] Intégrer CryptoAES/CryptoRSA (votre TP)
- [ ] Chiffrement/Déchiffrement messages
- [ ] Signature numérique

### **Jour 7 : Messagerie**
- [ ] Implémenter MessageDAO
- [ ] Implémenter MessageService
- [ ] Sauvegarde messages BDD
- [ ] Récupération conversations

### **Jour 8-9 : Interface JavaFX**
- [ ] LoginWindow (Login/Register)
- [ ] ChatWindow (principale)
- [ ] UserListPanel (liste utilisateurs)
- [ ] MessagePanel (affichage messages)
- [ ] Intégration Backend

### **Jour 10 : Tests + Finitions**
- [ ] Tests fonctionnels complets
- [ ] Correction bugs
- [ ] Documentation
- [ ] Préparation présentation

---

## ✅ **Checklist Minimum pour Réussir**

- [ ] Authentification fonctionnelle
- [ ] 2 utilisateurs peuvent se connecter simultanément
- [ ] Envoi/réception de messages
- [ ] Messages chiffrés avec AES
- [ ] Signature avec RSA
- [ ] Historique des messages
- [ ] Interface JavaFX présentable
- [ ] Base de données fonctionnelle
- [ ] Code organisé (MVC)

---

## 🚀 **Bonus (si temps restant)**

- [ ] Avatars utilisateurs
- [ ] Recherche d'utilisateurs
- [ ] Notifications en temps réel
- [ ] Indicateur "En ligne/Hors ligne"
- [ ] Suppression/Édition messages
- [ ] Groupes de chat
- [ ] Logs de sécurité
- [ ] Dashboard admin