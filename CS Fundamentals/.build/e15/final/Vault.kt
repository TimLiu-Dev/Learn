import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.IOException
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption
import java.security.GeneralSecurityException
import java.security.KeyStore
import java.security.KeyStoreException
import java.security.SecureRandom
import javax.crypto.AEADBadTagException
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import kotlin.system.exitProcess

// vault: encrypt files with envelope encryption.
//   File = header (magic, KEK id, wrapped DEK, nonce) + AES-GCM ciphertext and tag.
//   KEKs ("master-1", "master-2", ...) live in vault.p12; its password is read from the
//   file named by $VAULT_PASS_FILE, so no secret is ever in the source code or the repo.
val MAGIC = "E15V1".toByteArray(Charsets.US_ASCII)
val STORE: Path = Path.of("vault.p12")
val rng = SecureRandom()

class Header(val kekId: String, val wrappedDek: ByteArray, val nonce: ByteArray)

fun main(args: Array<String>) {
    try {
        when (args.firstOrNull()) {
            "init" -> init()
            "encrypt" -> encrypt(Path.of(args[1]), Path.of(args[2]))
            "decrypt" -> decrypt(Path.of(args[1]), Path.of(args[2]))
            "rotate" -> rotate(args.drop(1).map { Path.of(it) })
            else -> { System.err.println("usage: vault init | encrypt IN OUT | decrypt IN OUT | rotate FILE..."); exitProcess(2) }
        }
    } catch (e: AEADBadTagException) {
        System.err.println("vault: REFUSED, the file was modified or the key is wrong (${e.message})")
        exitProcess(1)
    } catch (e: Exception) {
        if (e !is GeneralSecurityException && e !is IOException) throw e
        System.err.println("vault: ${e.message}")
        exitProcess(1)
    }
}

fun init() {
    if (Files.exists(STORE)) throw IOException("vault.p12 already exists")
    val ks = KeyStore.getInstance("PKCS12").apply { load(null, null) }
    addKek(ks, "master-1")
    println("created vault.p12 with master-1")
}

fun encrypt(input: Path, out: Path) {
    val ks = keystore()
    val kekId = currentKek(ks)
    val dek = aesKey()                                       // a fresh data key for this file only
    val nonce = ByteArray(12).also(rng::nextBytes)
    val c = Cipher.getInstance("AES/GCM/NoPadding")
    c.init(Cipher.ENCRYPT_MODE, dek, GCMParameterSpec(128, nonce))
    c.updateAAD(MAGIC)
    val body = c.doFinal(Files.readAllBytes(input))
    writeAtomically(out, Header(kekId, wrap(kek(ks, kekId), dek), nonce), body)
    println("encrypted $input -> $out with a new DEK wrapped by $kekId")
}

fun decrypt(input: Path, out: Path) {
    val data = DataInputStream(ByteArrayInputStream(Files.readAllBytes(input)))
    val h = readHeader(data)
    val dek = unwrap(kek(keystore(), h.kekId), h.wrappedDek)
    val c = Cipher.getInstance("AES/GCM/NoPadding")
    c.init(Cipher.DECRYPT_MODE, dek, GCMParameterSpec(128, h.nonce))
    c.updateAAD(MAGIC)
    val plain = c.doFinal(data.readAllBytes())               // throws before we write a single byte
    Files.write(out, plain)
    println("decrypted $input -> $out (${plain.size} bytes, key ${h.kekId})")
}

// Rotation: add a new KEK, then re-wrap each file's DEK. The ciphertext is copied unchanged.
fun rotate(files: List<Path>) {
    val ks = keystore()
    val newId = "master-${currentKek(ks).removePrefix("master-").toInt() + 1}"
    addKek(ks, newId)
    for (f in files) {
        val data = DataInputStream(ByteArrayInputStream(Files.readAllBytes(f)))
        val h = readHeader(data)
        val dek = unwrap(kek(ks, h.kekId), h.wrappedDek)
        writeAtomically(f, Header(newId, wrap(kek(ks, newId), dek), h.nonce), data.readAllBytes())
        println("rotated $f: ${h.kekId} -> $newId")
    }
}

// ---- file format ----
fun writeAtomically(out: Path, h: Header, body: ByteArray) {
    val bytes = ByteArrayOutputStream()
    DataOutputStream(bytes).run {
        write(MAGIC)
        writeUTF(h.kekId)
        writeShort(h.wrappedDek.size)
        write(h.wrappedDek)
        write(h.nonce)
        write(body)
    }
    val tmp = out.resolveSibling("${out.fileName}.tmp")
    Files.write(tmp, bytes.toByteArray())
    Files.move(tmp, out, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE)
}

fun readHeader(d: DataInputStream): Header {
    if (!d.readNBytes(MAGIC.size).contentEquals(MAGIC)) throw IOException("not a vault file")
    val kekId = d.readUTF()
    val wrapped = d.readNBytes(d.readUnsignedShort())
    return Header(kekId, wrapped, d.readNBytes(12))
}

// ---- keys ----
fun password(): CharArray {
    val file = System.getenv("VAULT_PASS_FILE")
        ?: throw IOException("set VAULT_PASS_FILE to a file holding the keystore password")
    return Files.readString(Path.of(file)).trim().toCharArray()
}

fun keystore(): KeyStore = KeyStore.getInstance("PKCS12").apply {
    Files.newInputStream(STORE).use { load(it, password()) }
}

fun addKek(ks: KeyStore, id: String) {
    ks.setEntry(id, KeyStore.SecretKeyEntry(aesKey()), KeyStore.PasswordProtection(password()))
    Files.newOutputStream(STORE).use { ks.store(it, password()) }
}

fun currentKek(ks: KeyStore): String =
    ks.aliases().toList().maxBy { it.removePrefix("master-").toInt() }

fun kek(ks: KeyStore, id: String): SecretKey =
    ks.getKey(id, password()) as SecretKey? ?: throw KeyStoreException("no key $id in vault.p12")

fun aesKey(): SecretKey = KeyGenerator.getInstance("AES").apply { init(256) }.generateKey()

fun wrap(kek: SecretKey, dek: SecretKey): ByteArray =
    Cipher.getInstance("AES/KW/NoPadding").run { init(Cipher.WRAP_MODE, kek); wrap(dek) }

fun unwrap(kek: SecretKey, wrapped: ByteArray): SecretKey =
    Cipher.getInstance("AES/KW/NoPadding").run {
        init(Cipher.UNWRAP_MODE, kek)
        unwrap(wrapped, "AES", Cipher.SECRET_KEY) as SecretKey
    }
