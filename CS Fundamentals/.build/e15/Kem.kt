import java.security.KeyPairGenerator
import javax.crypto.KDF
import javax.crypto.KEM
import javax.crypto.KeyAgreement
import javax.crypto.spec.HKDFParameterSpec

// ML-KEM (FIPS 203) with the JDK's KEM API, then a hybrid secret shaped like X25519MLKEM768.
fun main() {
    // The receiver (the TLS client, in X25519MLKEM768) makes an ML-KEM key pair
    val mlkem = KeyPairGenerator.getInstance("ML-KEM-768").generateKeyPair()
    // The sender (the TLS server) encapsulates: a fresh shared secret plus a ciphertext for it
    val enc = KEM.getInstance("ML-KEM").newEncapsulator(mlkem.public).encapsulate()
    // The receiver decapsulates the ciphertext with its private key
    val received = KEM.getInstance("ML-KEM").newDecapsulator(mlkem.private).decapsulate(enc.encapsulation())

    println("ML-KEM-768 public key : ${mlkem.public.encoded.size} bytes encoded (1184 raw + X.509 wrapper)")
    println("ciphertext            : ${enc.encapsulation().size} bytes")
    println("shared secret         : ${enc.key().encoded.size} bytes, both sides equal: ${enc.key().encoded.contentEquals(received.encoded)}")

    // The classical half: an X25519 exchange, as TLS 1.3 does today
    val a = KeyPairGenerator.getInstance("X25519").generateKeyPair()
    val b = KeyPairGenerator.getInstance("X25519").generateKeyPair()
    val x25519 = KeyAgreement.getInstance("X25519").run {
        init(a.private)
        doPhase(b.public, true)
        generateSecret()
    }

    // X25519MLKEM768 (RFC 10024): shared secret = ML-KEM secret || X25519 secret, fed to the key schedule
    val hybrid = received.encoded + x25519
    val traffic = KDF.getInstance("HKDF-SHA256").deriveKey("AES",
        HKDFParameterSpec.ofExtract().addIKM(hybrid).thenExpand("e15 demo traffic key".toByteArray(), 32))
    println("hybrid input          : ${hybrid.size} bytes -> HKDF -> ${traffic.algorithm} key of ${traffic.encoded.size} bytes")
    println("an attacker must break: ML-KEM-768 AND X25519")
}
