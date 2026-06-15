package client.crypto;


import java.security.*;
import javax.crypto.Cipher;
import java.util.Base64;

public class RSAUtil {

    private PublicKey publicKey;
    private PrivateKey privateKey;

    public RSAUtil() throws Exception {
        KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
        generator.initialize(2048);
        KeyPair pair = generator.generateKeyPair();

        publicKey = pair.getPublic();
        privateKey = pair.getPrivate();
    }

    public static KeyPair generateKeyPair() {
    }

    public PublicKey getPublicKey() {
        return publicKey;
    }

    // chiffrer
    public String encrypt(String message, PublicKey key) throws Exception {
        Cipher cipher = Cipher.getInstance("RSA");
        cipher.init(Cipher.ENCRYPT_MODE, key);
        return Base64.getEncoder().encodeToString(cipher.doFinal(message.getBytes()));
    }

    // déchiffrer
    public String decrypt(String message) throws Exception {
        return null;
    }
}
