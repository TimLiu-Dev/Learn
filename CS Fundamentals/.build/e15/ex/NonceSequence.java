import javax.crypto.*;
import javax.crypto.spec.GCMParameterSpec;
import java.nio.ByteBuffer;
import java.util.HexFormat;

// SP 800-38D's deterministic construction: 4-byte fixed field (who) + 8-byte counter (how many).
public class NonceSequence {
    private final byte[] fixed;
    private long counter = 0;

    NonceSequence(byte[] fixed) {
        if (fixed.length != 4) throw new IllegalArgumentException("fixed field must be 4 bytes");
        this.fixed = fixed.clone();
    }

    byte[] next() {
        if (counter == Long.MAX_VALUE) throw new IllegalStateException("nonce space exhausted: rotate the key");
        return ByteBuffer.allocate(12).put(fixed).putLong(counter++).array();
    }

    public static void main(String[] args) throws Exception {
        KeyGenerator kg = KeyGenerator.getInstance("AES");
        kg.init(256);
        SecretKey key = kg.generateKey();
        NonceSequence nonces = new NonceSequence(new byte[] { 0, 0, 0, 42 });   // this is server 42
        for (String msg : new String[] { "first", "second", "third" }) {
            byte[] nonce = nonces.next();
            Cipher c = Cipher.getInstance("AES/GCM/NoPadding");
            c.init(Cipher.ENCRYPT_MODE, key, new GCMParameterSpec(128, nonce));
            System.out.println(HexFormat.of().formatHex(nonce) + "  " + c.doFinal(msg.getBytes()).length + " bytes sealed");
        }
    }
}
