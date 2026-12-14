import javax.crypto.*;
import javax.crypto.spec.GCMParameterSpec;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.security.*;
import java.util.*;

// vault: encrypt files with envelope encryption.
//   File = header (magic, KEK id, wrapped DEK, nonce) + AES-GCM ciphertext and tag.
//   KEKs ("master-1", "master-2", ...) live in vault.p12; its password is read from the
//   file named by $VAULT_PASS_FILE, so no secret is ever in the source code or the repo.
public class Vault {
    static final byte[] MAGIC = "E15V1".getBytes(StandardCharsets.US_ASCII);
    static final Path STORE = Path.of("vault.p12");
    static final SecureRandom RNG = new SecureRandom();

    record Header(String kekId, byte[] wrappedDek, byte[] nonce) { }

    public static void main(String[] args) throws Exception {
        try {
            switch (args.length == 0 ? "" : args[0]) {
                case "init" -> init();
                case "encrypt" -> encrypt(Path.of(args[1]), Path.of(args[2]));
                case "decrypt" -> decrypt(Path.of(args[1]), Path.of(args[2]));
                case "rotate" -> rotate(Arrays.stream(args).skip(1).map(Path::of).toList());
                default -> { System.err.println("usage: vault init | encrypt IN OUT | decrypt IN OUT | rotate FILE..."); System.exit(2); }
            }
        } catch (AEADBadTagException e) {
            System.err.println("vault: REFUSED, the file was modified or the key is wrong (" + e.getMessage() + ")");
            System.exit(1);
        } catch (GeneralSecurityException | IOException e) {
            System.err.println("vault: " + e.getMessage());
            System.exit(1);
        }
    }

    static void init() throws Exception {
        if (Files.exists(STORE)) throw new IOException("vault.p12 already exists");
        KeyStore ks = KeyStore.getInstance("PKCS12");
        ks.load(null, null);
        addKek(ks, "master-1");
        System.out.println("created vault.p12 with master-1");
    }

    static void encrypt(Path in, Path out) throws Exception {
        KeyStore ks = keystore();
        String kekId = currentKek(ks);
        SecretKey dek = aesKey();                               // a fresh data key for this file only
        byte[] nonce = new byte[12];
        RNG.nextBytes(nonce);
        Cipher c = Cipher.getInstance("AES/GCM/NoPadding");
        c.init(Cipher.ENCRYPT_MODE, dek, new GCMParameterSpec(128, nonce));
        c.updateAAD(MAGIC);
        byte[] body = c.doFinal(Files.readAllBytes(in));
        writeAtomically(out, new Header(kekId, wrap(kek(ks, kekId), dek), nonce), body);
        System.out.println("encrypted " + in + " -> " + out + " with a new DEK wrapped by " + kekId);
    }

    static void decrypt(Path in, Path out) throws Exception {
        DataInputStream data = new DataInputStream(new ByteArrayInputStream(Files.readAllBytes(in)));
        Header h = readHeader(data);
        SecretKey dek = unwrap(kek(keystore(), h.kekId()), h.wrappedDek());
        Cipher c = Cipher.getInstance("AES/GCM/NoPadding");
        c.init(Cipher.DECRYPT_MODE, dek, new GCMParameterSpec(128, h.nonce()));
        c.updateAAD(MAGIC);
        byte[] plain = c.doFinal(data.readAllBytes());          // throws before we write a single byte
        Files.write(out, plain);
        System.out.println("decrypted " + in + " -> " + out + " (" + plain.length + " bytes, key " + h.kekId() + ")");
    }

    // Rotation: add a new KEK, then re-wrap each file's DEK. The ciphertext is copied unchanged.
    static void rotate(List<Path> files) throws Exception {
        KeyStore ks = keystore();
        String newId = "master-" + (Integer.parseInt(currentKek(ks).substring(7)) + 1);
        addKek(ks, newId);
        for (Path f : files) {
            DataInputStream data = new DataInputStream(new ByteArrayInputStream(Files.readAllBytes(f)));
            Header h = readHeader(data);
            SecretKey dek = unwrap(kek(ks, h.kekId()), h.wrappedDek());
            writeAtomically(f, new Header(newId, wrap(kek(ks, newId), dek), h.nonce()), data.readAllBytes());
            System.out.println("rotated " + f + ": " + h.kekId() + " -> " + newId);
        }
    }

    // ---- file format ----
    static void writeAtomically(Path out, Header h, byte[] body) throws IOException {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        DataOutputStream d = new DataOutputStream(bytes);
        d.write(MAGIC);
        d.writeUTF(h.kekId());
        d.writeShort(h.wrappedDek().length);
        d.write(h.wrappedDek());
        d.write(h.nonce());
        d.write(body);
        Path tmp = out.resolveSibling(out.getFileName() + ".tmp");
        Files.write(tmp, bytes.toByteArray());
        Files.move(tmp, out, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
    }

    static Header readHeader(DataInputStream d) throws IOException {
        if (!Arrays.equals(d.readNBytes(MAGIC.length), MAGIC)) throw new IOException("not a vault file");
        String kekId = d.readUTF();
        byte[] wrapped = d.readNBytes(d.readUnsignedShort());
        return new Header(kekId, wrapped, d.readNBytes(12));
    }

    // ---- keys ----
    static char[] password() throws IOException {
        String file = System.getenv("VAULT_PASS_FILE");
        if (file == null) throw new IOException("set VAULT_PASS_FILE to a file holding the keystore password");
        return Files.readString(Path.of(file)).strip().toCharArray();
    }

    static KeyStore keystore() throws Exception {
        KeyStore ks = KeyStore.getInstance("PKCS12");
        try (InputStream in = Files.newInputStream(STORE)) { ks.load(in, password()); }
        return ks;
    }

    static void addKek(KeyStore ks, String id) throws Exception {
        ks.setEntry(id, new KeyStore.SecretKeyEntry(aesKey()), new KeyStore.PasswordProtection(password()));
        try (OutputStream out = Files.newOutputStream(STORE)) { ks.store(out, password()); }
    }

    static String currentKek(KeyStore ks) throws KeyStoreException {
        return Collections.list(ks.aliases()).stream()
                .max(Comparator.comparingInt(a -> Integer.parseInt(a.substring(7)))).orElseThrow();
    }

    static SecretKey kek(KeyStore ks, String id) throws Exception {
        Key k = ks.getKey(id, password());
        if (k == null) throw new KeyStoreException("no key " + id + " in vault.p12");
        return (SecretKey) k;
    }

    static SecretKey aesKey() throws NoSuchAlgorithmException {
        KeyGenerator kg = KeyGenerator.getInstance("AES");
        kg.init(256);
        return kg.generateKey();
    }

    static byte[] wrap(SecretKey kek, SecretKey dek) throws GeneralSecurityException {
        Cipher c = Cipher.getInstance("AES/KW/NoPadding");
        c.init(Cipher.WRAP_MODE, kek);
        return c.wrap(dek);
    }

    static SecretKey unwrap(SecretKey kek, byte[] wrapped) throws GeneralSecurityException {
        Cipher c = Cipher.getInstance("AES/KW/NoPadding");
        c.init(Cipher.UNWRAP_MODE, kek);
        return (SecretKey) c.unwrap(wrapped, "AES", Cipher.SECRET_KEY);
    }
}
