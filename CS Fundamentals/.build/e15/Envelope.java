import javax.crypto.*;
import javax.crypto.spec.GCMParameterSpec;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.security.*;
import java.util.*;

// Envelope encryption: each record gets its own data key (DEK); a key-encryption key (KEK) wraps it.
public class Envelope {
    static final char[] PASS = "e15-test-only".toCharArray();      // a throwaway test keystore
    static final SecureRandom RNG = new SecureRandom();

    record Sealed(String rowId, String kekId, byte[] wrappedDek, byte[] nonce, byte[] ciphertext) { }

    public static void main(String[] args) throws Exception {
        // The KEK lives in a keystore file, never next to the data
        Path store = Files.createTempFile("e15-keks", ".p12");
        KeyStore ks = KeyStore.getInstance("PKCS12");
        ks.load(null, null);
        ks.setEntry("kek-v1", new KeyStore.SecretKeyEntry(aesKey()), new KeyStore.PasswordProtection(PASS));
        save(ks, store);

        List<Sealed> rows = new ArrayList<>();
        List<String> cards = List.of("alice: 4111-1111", "bob: 5500-0000", "cleo: 3400-0000");
        for (int i = 0; i < cards.size(); i++)
            rows.add(seal(load(store), "kek-v1", "row-" + i, cards.get(i).getBytes(StandardCharsets.UTF_8)));
        Sealed first = rows.get(0);
        System.out.printf("sealed %d rows; row-0: kek=%s wrapped DEK %d bytes, ciphertext %d bytes%n",
                rows.size(), first.kekId(), first.wrappedDek().length, first.ciphertext().length);
        System.out.println("distinct wrapped DEKs: " + rows.stream().map(r -> HexFormat.of().formatHex(r.wrappedDek())).distinct().count());

        // Rotate: new KEK, re-wrap every DEK. The bulk ciphertext is not touched.
        KeyStore k2 = load(store);
        k2.setEntry("kek-v2", new KeyStore.SecretKeyEntry(aesKey()), new KeyStore.PasswordProtection(PASS));
        save(k2, store);
        String before = digest(rows);
        rows.replaceAll(r -> rewrap(r, "kek-v2", store));
        System.out.println("after rotation: kek=" + rows.get(0).kekId() + ", ciphertext unchanged: " + before.equals(digest(rows)));

        // Retire v1. Rows still open, because they no longer need it.
        KeyStore k3 = load(store);
        k3.deleteEntry("kek-v1");
        save(k3, store);
        for (Sealed r : rows) System.out.println("open " + r.rowId() + ": " + new String(open(load(store), r), StandardCharsets.UTF_8));
        System.out.println("keystore now holds: " + Collections.list(load(store).aliases()));
        Files.delete(store);
    }

    static Sealed seal(KeyStore ks, String kekId, String rowId, byte[] plain) throws Exception {
        SecretKey dek = aesKey();                                   // fresh per record: never reused
        byte[] nonce = new byte[12];
        RNG.nextBytes(nonce);
        Cipher c = Cipher.getInstance("AES/GCM/NoPadding");
        c.init(Cipher.ENCRYPT_MODE, dek, new GCMParameterSpec(128, nonce));
        c.updateAAD(rowId.getBytes(StandardCharsets.UTF_8));  // binds the ciphertext to its row
        byte[] ct = c.doFinal(plain);
        return new Sealed(rowId, kekId, wrap(kek(ks, kekId), dek), nonce, ct);
    }

    static byte[] open(KeyStore ks, Sealed r) throws Exception {
        SecretKey dek = unwrap(kek(ks, r.kekId()), r.wrappedDek());
        Cipher c = Cipher.getInstance("AES/GCM/NoPadding");
        c.init(Cipher.DECRYPT_MODE, dek, new GCMParameterSpec(128, r.nonce()));
        c.updateAAD(r.rowId().getBytes(StandardCharsets.UTF_8));
        return c.doFinal(r.ciphertext());
    }

    // Rotation touches 40 bytes per row: unwrap with the old KEK, wrap with the new one
    static Sealed rewrap(Sealed r, String newKek, Path store) {
        try {
            KeyStore ks = load(store);
            SecretKey dek = unwrap(kek(ks, r.kekId()), r.wrappedDek());
            return new Sealed(r.rowId(), newKek, wrap(kek(ks, newKek), dek), r.nonce(), r.ciphertext());
        } catch (Exception e) { throw new IllegalStateException(e); }
    }

    // AES Key Wrap (RFC 3394): a mode built for encrypting keys, no nonce needed
    static byte[] wrap(SecretKey kek, SecretKey dek) throws Exception {
        Cipher c = Cipher.getInstance("AES/KW/NoPadding");
        c.init(Cipher.WRAP_MODE, kek);
        return c.wrap(dek);
    }

    static SecretKey unwrap(SecretKey kek, byte[] wrapped) throws Exception {
        Cipher c = Cipher.getInstance("AES/KW/NoPadding");
        c.init(Cipher.UNWRAP_MODE, kek);
        return (SecretKey) c.unwrap(wrapped, "AES", Cipher.SECRET_KEY);
    }

    static SecretKey aesKey() throws Exception {
        KeyGenerator kg = KeyGenerator.getInstance("AES");
        kg.init(256);
        return kg.generateKey();
    }

    static SecretKey kek(KeyStore ks, String id) throws Exception {
        SecretKey k = (SecretKey) ks.getKey(id, PASS);
        if (k == null) throw new KeyStoreException("no KEK " + id);
        return k;
    }

    static KeyStore load(Path p) throws Exception {
        KeyStore ks = KeyStore.getInstance("PKCS12");
        try (var in = Files.newInputStream(p)) { ks.load(in, PASS); }
        return ks;
    }

    static void save(KeyStore ks, Path p) throws Exception {
        try (var out = Files.newOutputStream(p)) { ks.store(out, PASS); }
    }

    static String digest(List<Sealed> rows) throws Exception {
        MessageDigest md = MessageDigest.getInstance("SHA-256");
        for (Sealed r : rows) md.update(r.ciphertext());
        return HexFormat.of().formatHex(md.digest());
    }
}
