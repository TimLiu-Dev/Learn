import javax.crypto.*;
import javax.crypto.spec.GCMParameterSpec;
import java.nio.charset.StandardCharsets;
import java.security.InvalidAlgorithmParameterException;
import java.security.SecureRandom;

// AES-GCM with the JDK: nonce, tag, associated data, and what tampering looks like.
public class Aead {
    static final SecureRandom RNG = new SecureRandom();

    public static void main(String[] args) throws Exception {
        KeyGenerator kg = KeyGenerator.getInstance("AES");
        kg.init(256);
        SecretKey key = kg.generateKey();                 // a fresh test key, never printed

        byte[] nonce = new byte[12];                       // 96-bit nonce, the size GCM is built for
        RNG.nextBytes(nonce);
        byte[] aad = "invoice-42 v1".getBytes(StandardCharsets.UTF_8);       // authenticated, not secret
        byte[] plain = "pay 100 EUR to Ana".getBytes(StandardCharsets.UTF_8);

        Cipher enc = Cipher.getInstance("AES/GCM/NoPadding");
        enc.init(Cipher.ENCRYPT_MODE, key, new GCMParameterSpec(128, nonce));
        enc.updateAAD(aad);
        byte[] sealed = enc.doFinal(plain);                // ciphertext followed by a 16-byte tag
        System.out.println("plaintext   " + plain.length + " bytes, sealed " + sealed.length
                + " bytes (" + plain.length + " ciphertext + " + (sealed.length - plain.length) + " tag)");
        System.out.println("open        " + new String(open(key, nonce, aad, sealed), StandardCharsets.UTF_8));

        byte[] flipped = sealed.clone();
        flipped[4] ^= 1;                                   // one bit of the ciphertext
        System.out.println("bit flip    " + attempt(key, nonce, aad, flipped));
        System.out.println("other aad   " + attempt(key, nonce, "invoice-42 v2".getBytes(StandardCharsets.UTF_8), sealed));
        byte[] otherNonce = nonce.clone();
        otherNonce[0] ^= 1;
        System.out.println("other nonce " + attempt(key, otherNonce, aad, sealed));

        // The JDK refuses to encrypt twice with one Cipher object and the same key and nonce
        try {
            enc.init(Cipher.ENCRYPT_MODE, key, new GCMParameterSpec(128, nonce));
            System.out.println("reuse       allowed");
        } catch (InvalidAlgorithmParameterException e) {
            System.out.println("reuse       " + e.getClass().getSimpleName() + ": " + e.getMessage());
        }
        System.out.println("nonce       " + nonce.length + " bytes, stored in the clear next to the ciphertext");
    }

    static byte[] open(SecretKey key, byte[] nonce, byte[] aad, byte[] sealed) throws Exception {
        Cipher dec = Cipher.getInstance("AES/GCM/NoPadding");
        dec.init(Cipher.DECRYPT_MODE, key, new GCMParameterSpec(128, nonce));
        dec.updateAAD(aad);
        return dec.doFinal(sealed);                        // checks the tag before returning anything
    }

    static String attempt(SecretKey key, byte[] nonce, byte[] aad, byte[] sealed) {
        try {
            return "opened?! " + new String(open(key, nonce, aad, sealed), StandardCharsets.UTF_8);
        } catch (Exception e) {
            return e.getClass().getSimpleName() + ": " + e.getMessage();
        }
    }
}
