import javax.crypto.*;
import javax.crypto.spec.HKDFParameterSpec;
import java.nio.charset.StandardCharsets;
import java.security.*;
import java.util.Arrays;

// ML-KEM (FIPS 203) with the JDK's KEM API, then a hybrid secret shaped like X25519MLKEM768.
public class Kem {
    public static void main(String[] args) throws Exception {
        // The receiver (the TLS client, in X25519MLKEM768) makes an ML-KEM key pair
        KeyPair mlkem = KeyPairGenerator.getInstance("ML-KEM-768").generateKeyPair();
        // The sender (the TLS server) encapsulates: a fresh shared secret plus a ciphertext for it
        KEM.Encapsulated enc = KEM.getInstance("ML-KEM").newEncapsulator(mlkem.getPublic()).encapsulate();
        // The receiver decapsulates the ciphertext with its private key
        SecretKey received = KEM.getInstance("ML-KEM").newDecapsulator(mlkem.getPrivate()).decapsulate(enc.encapsulation());

        System.out.println("ML-KEM-768 public key : " + mlkem.getPublic().getEncoded().length + " bytes encoded ("
                + "1184 raw + X.509 wrapper)");
        System.out.println("ciphertext            : " + enc.encapsulation().length + " bytes");
        System.out.println("shared secret         : " + enc.key().getEncoded().length + " bytes, both sides equal: "
                + Arrays.equals(enc.key().getEncoded(), received.getEncoded()));

        // The classical half: an X25519 exchange, as TLS 1.3 does today
        KeyPair a = KeyPairGenerator.getInstance("X25519").generateKeyPair();
        KeyPair b = KeyPairGenerator.getInstance("X25519").generateKeyPair();
        KeyAgreement ka = KeyAgreement.getInstance("X25519");
        ka.init(a.getPrivate());
        ka.doPhase(b.getPublic(), true);
        byte[] x25519 = ka.generateSecret();

        // X25519MLKEM768 (RFC 10024): shared secret = ML-KEM secret || X25519 secret, fed to the key schedule
        byte[] hybrid = new byte[64];
        System.arraycopy(received.getEncoded(), 0, hybrid, 0, 32);
        System.arraycopy(x25519, 0, hybrid, 32, 32);
        KDF hkdf = KDF.getInstance("HKDF-SHA256");
        SecretKey traffic = hkdf.deriveKey("AES", HKDFParameterSpec.ofExtract().addIKM(hybrid)
                .thenExpand("e15 demo traffic key".getBytes(StandardCharsets.UTF_8), 32));
        System.out.println("hybrid input          : " + hybrid.length + " bytes -> HKDF -> " + traffic.getAlgorithm()
                + " key of " + traffic.getEncoded().length + " bytes");
        System.out.println("an attacker must break: ML-KEM-768 AND X25519");
    }
}
