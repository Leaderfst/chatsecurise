package tests;


import client.crypto.AESUtil;
import security.AESManager;
import security.RSAKeyManager;
import serveur.security.RSAKeyManager;
import serveur.util.LoggerUtil;
import util.LoggerUtil;

import javax.crypto.SecretKey;
import java.security.KeyPair;

public class CryptoTest {

    public static void main(String[] args) {

        LoggerUtil LoggerUtil = null;
        try {
            serveur.util.LoggerUtil.security("TEST CRYPTO START");

            // 🔐 AES
            AESUtil AESManager = null;
            SecretKey aesKey = AESUtil.generateKey();

            String msg = "Secret message";
            String encrypted = AESUtil.encrypt(msg, aesKey);
            String decrypted = AESUtil.decrypt(encrypted, aesKey);

            System.out.println("AES original: " + msg);
            System.out.println("AES decrypted: " + decrypted);

            // 🔑 RSA
            serveur.security.RSAKeyManager RSAKeyManager = null;
            KeyPair pair = serveur.security.RSAKeyManager.generateKeyPair();

            serveur.security.RSAKeyManager.addPublicKey("bob", pair.getPublic());

            System.out.println("RSA key stored: " + serveur.security.RSAKeyManager.hasKey("bob"));

            serveur.util.LoggerUtil.security("TEST CRYPTO END");

        } catch (Exception e) {
            serveur.util.LoggerUtil.error("Crypto test error: " + e.getMessage());
        }
    }
}