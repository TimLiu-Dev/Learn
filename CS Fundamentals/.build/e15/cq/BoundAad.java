import javax.crypto.*;
import javax.crypto.spec.GCMParameterSpec;

public class BoundAad {
    public static void main(String[] args) throws Exception {
        KeyGenerator kg = KeyGenerator.getInstance("AES");
        kg.init(256);
        SecretKey dek = kg.generateKey();
        byte[] nonce = new byte[12];
        new java.security.SecureRandom().nextBytes(nonce);

        Cipher c = Cipher.getInstance("AES/GCM/NoPadding");
        c.init(Cipher.ENCRYPT_MODE, dek, new GCMParameterSpec(128, nonce));
        c.updateAAD("kek-v1".getBytes());                 // the AAD names the KEK...
        byte[] sealed = c.doFinal("hello".getBytes());

        // ...then the KEK is rotated, and the reader passes the new name
        Cipher d = Cipher.getInstance("AES/GCM/NoPadding");
        d.init(Cipher.DECRYPT_MODE, dek, new GCMParameterSpec(128, nonce));
        d.updateAAD("kek-v2".getBytes());
        try {
            System.out.println(new String(d.doFinal(sealed)));
        } catch (AEADBadTagException e) {
            System.out.println("refused: " + e.getMessage());
        }
    }
}
