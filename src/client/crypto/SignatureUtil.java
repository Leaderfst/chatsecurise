package client.crypto;

import java.security.*;

public class SignatureUtil {

    // ✍️ signer un message
    public static byte[] sign(String message, PrivateKey privateKey) throws Exception {

        Signature signature = Signature.getInstance("SHA256withRSA");

        signature.initSign(privateKey);
        signature.update(message.getBytes());

        return signature.sign();
    }

    // 🔍 vérifier signature
    public static boolean verify(String message, byte[] signatureBytes, PublicKey publicKey) throws Exception {

        Signature signature = Signature.getInstance("SHA256withRSA");

        signature.initVerify(publicKey);
        signature.update(message.getBytes());

        return signature.verify(signatureBytes);
    }

    public boolean verify(String password, String storedHash) {
        return false;
    }
}
