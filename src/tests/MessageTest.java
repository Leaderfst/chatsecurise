package tests;



import serveur.util.LoggerUtil;
import serveur.service.MessageService;
import serveur.security.AESManager;

import javax.crypto.SecretKey;

public class MessageTest {

    public static void main(String[] args) {

        try {
            LoggerUtil.log("TEST MESSAGE START");

            SecretKey key = AESManager.generateKey();

            MessageService service = new MessageService(key);

            String message = "Bonjour sécurisé";

            String encrypted = service.prepareMessage(message);
            String decrypted = service.readMessage(encrypted);

            System.out.println("Original: " + message);
            System.out.println("Encrypted: " + encrypted);
            System.out.println("Decrypted: " + decrypted);

            LoggerUtil.log("TEST MESSAGE END");

        } catch (Exception e) {
            LoggerUtil.error("Erreur test message: " + e.getMessage());
        }
    }
}
