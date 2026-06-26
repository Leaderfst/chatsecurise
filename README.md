# Chat Sécurisé Multi-utilisateurs

Projet réalisé dans le cadre du module **Java Standard**.

## Description

Cette application permet à plusieurs utilisateurs d'échanger des messages privés de manière sécurisée.

Les messages sont protégés à l'aide d'un chiffrement hybride :

* RSA : chiffrement des clés AES
* AES : chiffrement des messages
* Signature numérique RSA

---

# Technologies utilisées

* Java 17
* JavaFX
* Maven
* PostgreSQL
* JDBC
* Java Cryptography Architecture (JCA)

---

# Prérequis

* JDK 17 ou supérieur
* Maven
* PostgreSQL 15 ou supérieur
* Git

Vérification :

```bash
java -version
mvn -version
psql --version
```

---

# Installation

## 1. Cloner le dépôt

```bash
git clone https://github.com/Leaderfst/chatsecurise.git
cd chatsecurise
```

---

## 2. Configurer PostgreSQL

Créer une base de données :

```sql
CREATE DATABASE chat_secure;
```

## 3. Créer les tables

Exécuter le script SQL :

```bash
psql -U postgres -d chat_secure -f src/sql/crebase_postgres_22_06-edited.sql
```

Ou depuis **pgAdmin** :

```
Tools
    └── Query Tool
            └── Ouvrir create_database.sql
                    └── Execute
```

---

## 4. Configurer la connexion JDBC

Modifier le fichier :

```
src/main/resources/database.properties
```

Exemple :

```properties
db.url=jdbc:postgresql://localhost:5432/chat_secure
db.username=postgres
db.password=votreMotDePasse
```

---

## 5. Compiler le projet

```bash
mvn clean install # ou mvn compile
```

---

## 6. Lancer l'application

Lancer le serveur
Dans IntelliJ, ouvrez src/main/MainServer.java, cliquez sur la flèche verte à côté de main(), ou dans le terminal du projet :

```bash
mvn compile
mvn exec:java -Dexec.mainClass="main.MainServer"
```
Vous devez voir dans la console :
```bash
[INFO] ... - Serveur lancé sur le port 5000
[INFO] ... - Serveur en attente de connexions...
```
Étape 5 — Lancer le client
Ouvrez un second terminal (ou une seconde configuration Run dans IntelliJ), puis lancez src/main/MainClient.java :
```bash
mvn exec:java -Dexec.mainClass="main.MainClient"
```
La fenêtre de login Swing s'ouvre.

---

# Fonctionnalités

* Authentification des utilisateurs
* Gestion des comptes utilisateurs
* Recherche d'utilisateurs
* Messagerie privée
* Historique des conversations
* Chiffrement RSA
* Chiffrement AES
* Signature numérique
* Gestion des profils

---

# Tests

Compiler et exécuter les tests :

```bash
mvn compile
# Lancer les tests dans l'ordre
mvn exec:java -Dexec.mainClass="tests.DatabaseTest"
mvn exec:java -Dexec.mainClass="tests.MessageTest"
mvn exec:java -Dexec.mainClass="tests.AuthTest"
mvn exec:java -Dexec.mainClass="tests.CryptoTest"
```

Compiler sans exécuter les tests :

```bash
mvn clean package -DskipTests
```

---

# Équipe

Projet réalisé par les étudiants du Master.

---

# Licence

Projet académique.
