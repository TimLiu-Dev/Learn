import javax.crypto.*;
import javax.crypto.spec.GCMParameterSpec;
import java.nio.charset.StandardCharsets;
import java.util.*;

// Two ways to misuse AES: reusing a GCM nonce, and ECB mode.
public class Misuse {
    public static void main(String[] args) throws Exception {
        KeyGenerator kg = KeyGenerator.getInstance("AES");
        kg.init(256);
        SecretKey key = kg.generateKey();

        System.out.println("== One nonce, two messages (two Cipher objects, so the JDK can't stop it)");
        byte[] nonce = new byte[12];                       // a "constant nonce" bug: all zeros, every time
        byte[] p1 = "Meet at the bridge at 9pm".getBytes(StandardCharsets.UTF_8);
        byte[] p2 = "Bring the key to the boss".getBytes(StandardCharsets.UTF_8);
        byte[] c1 = gcm(key, nonce, p1), c2 = gcm(key, nonce, p2);
        byte[] x = xor(c1, c2, p1.length);                 // ciphertexts only, tags ignored
        System.out.println("c1 xor c2 == p1 xor p2 ? " + Arrays.equals(x, xor(p1, p2, p1.length)));
        // An attacker who knows (or guesses) p1 gets p2 without the key:
        System.out.println("recovered p2: " + new String(xor(x, p1, p1.length), StandardCharsets.UTF_8));

        System.out.println();
        System.out.println("== A 24 x 8 bitmap, one AES block (16 bytes) per pixel");
        String[] picture = {
            "........................",
            ".####...##....####......",
            ".#.......#....#.........",
            ".###.....#....###.......",
            ".#.......#.......#......",
            ".####...###...###.......",
            "........................",
            "........................" };
        byte[] bitmap = new byte[24 * 8 * 16];
        for (int i = 0; i < 24 * 8; i++)
            Arrays.fill(bitmap, i * 16, i * 16 + 16, picture[i / 24].charAt(i % 24) == '#' ? (byte) 0xFF : 0);

        Cipher ecb = Cipher.getInstance("AES/ECB/NoPadding");
        ecb.init(Cipher.ENCRYPT_MODE, key);
        show("AES/ECB", ecb.doFinal(bitmap));
        byte[] fresh = new byte[12];
        new java.security.SecureRandom().nextBytes(fresh);
        show("AES/GCM", Arrays.copyOf(gcm(key, fresh, bitmap), bitmap.length));

        Cipher dflt = Cipher.getInstance("AES");          // no mode, no padding named
        dflt.init(Cipher.ENCRYPT_MODE, key);
        byte[] out = dflt.doFinal(new byte[32]);           // two identical zero blocks
        System.out.println("Cipher.getInstance(\"AES\"): 32 bytes in, " + out.length + " out, block 1 == block 2: "
                + Arrays.equals(out, 0, 16, out, 16, 32));
    }

    static byte[] gcm(SecretKey key, byte[] nonce, byte[] plain) throws Exception {
        Cipher c = Cipher.getInstance("AES/GCM/NoPadding");
        c.init(Cipher.ENCRYPT_MODE, key, new GCMParameterSpec(128, nonce));
        return c.doFinal(plain);
    }

    static byte[] xor(byte[] a, byte[] b, int n) {
        byte[] out = new byte[n];
        for (int i = 0; i < n; i++) out[i] = (byte) (a[i] ^ b[i]);
        return out;
    }

    // Print the ciphertext as a picture: the most common repeated block is ' ', other blocks get letters
    static void show(String label, byte[] ct) {
        Map<String, Integer> count = new HashMap<>();
        List<String> blocks = new ArrayList<>();
        for (int i = 0; i < ct.length; i += 16) {
            String b = HexFormat.of().formatHex(ct, i, i + 16);
            blocks.add(b);
            count.merge(b, 1, Integer::sum);
        }
        String common = Collections.max(count.entrySet(), Map.Entry.comparingByValue()).getKey();
        Map<String, Character> symbol = new HashMap<>();
        System.out.println(label + ": " + count.size() + " distinct blocks out of " + blocks.size());
        for (int row = 0; row < 8; row++) {
            StringBuilder line = new StringBuilder("  ");
            for (int col = 0; col < 24; col++) {
                String b = blocks.get(row * 24 + col);
                line.append(b.equals(common) && count.get(b) > 1 ? ' ' : symbol.computeIfAbsent(b, k -> (char) ('A' + symbol.size() % 26)));
            }
            System.out.println(line);
        }
    }
}
