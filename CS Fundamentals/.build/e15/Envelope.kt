import java.nio.file.Files
import java.nio.file.Path
import java.security.KeyStore
import java.security.KeyStoreException
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

// Envelope encryption: each record gets its own data key (DEK); a key-encryption key (KEK) wraps it.
val PASS = "e15-test-only".toCharArray() // a throwaway test keystore
val rng = SecureRandom()

class Sealed(val rowId: String, val kekId: String, val wrappedDek: ByteArray, val nonce: ByteArray, val ciphertext: ByteArray)

fun main() {
    // The KEK lives in a keystore file, never next to the data
    val store = Files.createTempFile("e15-keks", ".p12")
    val ks = KeyStore.getInstance("PKCS12").apply { load(null, null) }
    ks.setEntry("kek-v1", KeyStore.SecretKeyEntry(aesKey()), KeyStore.PasswordProtection(PASS))
    save(ks, store)

    val cards = listOf("alice: 4111-1111", "bob: 5500-0000", "cleo: 3400-0000")
    var rows = cards.mapIndexed { i, s -> seal(load(store), "kek-v1", "row-$i", s.toByteArray()) }
    val first = rows[0]
    println("sealed ${rows.size} rows; row-0: kek=${first.kekId} wrapped DEK ${first.wrappedDek.size} bytes, ciphertext ${first.ciphertext.size} bytes")
    println("distinct wrapped DEKs: ${rows.map { it.wrappedDek.toHexString() }.distinct().size}")

    // Rotate: new KEK, re-wrap every DEK. The bulk ciphertext is not touched.
    val k2 = load(store)
    k2.setEntry("kek-v2", KeyStore.SecretKeyEntry(aesKey()), KeyStore.PasswordProtection(PASS))
    save(k2, store)
    val before = digest(rows)
    rows = rows.map { rewrap(it, "kek-v2", load(store)) }
    println("after rotation: kek=${rows[0].kekId}, ciphertext unchanged: ${before == digest(rows)}")

    // Retire v1. Rows still open, because they no longer need it.
    val k3 = load(store)
    k3.deleteEntry("kek-v1")
    save(k3, store)
    for (r in rows) println("open ${r.rowId}: ${open(load(store), r).decodeToString()}")
    println("keystore now holds: ${load(store).aliases().toList()}")
    Files.delete(store)
}

fun seal(ks: KeyStore, kekId: String, rowId: String, plain: ByteArray): Sealed {
    val dek = aesKey()                                       // fresh per record: never reused
    val nonce = ByteArray(12).also(rng::nextBytes)
    val c = Cipher.getInstance("AES/GCM/NoPadding")
    c.init(Cipher.ENCRYPT_MODE, dek, GCMParameterSpec(128, nonce))
    c.updateAAD(rowId.toByteArray())                         // binds the ciphertext to its row
    return Sealed(rowId, kekId, wrap(kek(ks, kekId), dek), nonce, c.doFinal(plain))
}

fun open(ks: KeyStore, r: Sealed): ByteArray {
    val dek = unwrap(kek(ks, r.kekId), r.wrappedDek)
    val c = Cipher.getInstance("AES/GCM/NoPadding")
    c.init(Cipher.DECRYPT_MODE, dek, GCMParameterSpec(128, r.nonce))
    c.updateAAD(r.rowId.toByteArray())
    return c.doFinal(r.ciphertext)
}

// Rotation touches 40 bytes per row: unwrap with the old KEK, wrap with the new one
fun rewrap(r: Sealed, newKek: String, ks: KeyStore): Sealed {
    val dek = unwrap(kek(ks, r.kekId), r.wrappedDek)
    return Sealed(r.rowId, newKek, wrap(kek(ks, newKek), dek), r.nonce, r.ciphertext)
}

// AES Key Wrap (RFC 3394): a mode built for encrypting keys, no nonce needed
fun wrap(kek: SecretKey, dek: SecretKey): ByteArray =
    Cipher.getInstance("AES/KW/NoPadding").run { init(Cipher.WRAP_MODE, kek); wrap(dek) }

fun unwrap(kek: SecretKey, wrapped: ByteArray): SecretKey =
    Cipher.getInstance("AES/KW/NoPadding").run {
        init(Cipher.UNWRAP_MODE, kek)
        unwrap(wrapped, "AES", Cipher.SECRET_KEY) as SecretKey
    }

fun aesKey(): SecretKey = KeyGenerator.getInstance("AES").apply { init(256) }.generateKey()

fun kek(ks: KeyStore, id: String): SecretKey =
    ks.getKey(id, PASS) as SecretKey? ?: throw KeyStoreException("no KEK $id")

fun load(p: Path): KeyStore = KeyStore.getInstance("PKCS12").apply { Files.newInputStream(p).use { load(it, PASS) } }

fun save(ks: KeyStore, p: Path) = Files.newOutputStream(p).use { ks.store(it, PASS) }

fun digest(rows: List<Sealed>): String {
    val md = MessageDigest.getInstance("SHA-256")
    rows.forEach { md.update(it.ciphertext) }
    return md.digest().toHexString()
}
