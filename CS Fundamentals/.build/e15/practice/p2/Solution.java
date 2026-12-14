import java.util.*;

public class Practice {
    // Two ciphertexts made with the same key and nonce: c1 = p1 xor ks, c2 = p2 xor ks.
    // You know p1. Return p2 (as long as the shorter of c2 and p1).
    static byte[] recover(byte[] c1, byte[] c2, byte[] p1) {
        byte[] p2 = new byte[Math.min(c2.length, p1.length)];
        for (int i = 0; i < p2.length; i++) p2[i] = (byte) (c1[i] ^ c2[i] ^ p1[i]);
        return p2;
    }

    // True if any 16-byte block occurs more than once.
    static boolean looksLikeEcb(byte[] ct) {
        Set<String> seen = new HashSet<>();               // HexFormat strings have value equality; byte[] doesn't
        for (int start = 0; start + 16 <= ct.length; start += 16) {
            if (!seen.add(HexFormat.of().formatHex(ct, start, start + 16))) return true;
        }
        return false;
    }

    // CHECKS
    // A stand-in for the AES-GCM keystream of one (key, nonce) pair
    static byte[] keystream(int seed, int n) { byte[] b = new byte[n]; new Random(seed).nextBytes(b); return b; }
    static byte[] xorWith(byte[] p, byte[] ks) { byte[] o = new byte[p.length]; for (int i = 0; i < p.length; i++) o[i] = (byte) (p[i] ^ ks[i]); return o; }
    static byte[] concat(byte[]... parts) {
        java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream();
        for (byte[] p : parts) out.writeBytes(p);
        return out.toByteArray();
    }

    public static void main(String[] args) {
        check("a reused nonce gives away the second message", "Bring the key to the boss", () -> {
            byte[] ks = keystream(7, 64);
            byte[] p1 = "Meet at the bridge at 9pm".getBytes(), p2 = "Bring the key to the boss".getBytes();
            return new String(recover(xorWith(p1, ks), xorWith(p2, ks), p1));
        });
        check("you only learn as much as you know", "a muc", () -> {
            byte[] ks = keystream(8, 64);
            byte[] p1 = "short".getBytes(), p2 = "a much longer secret".getBytes();
            return new String(recover(xorWith(p1, ks), xorWith(p2, ks), p1));
        });
        check("ECB on a repeated block is spotted", true, () -> {
            byte[] block = keystream(1, 16);
            return looksLikeEcb(concat(keystream(2, 32), block, keystream(3, 16), block));
        });
        check("random-looking ciphertext is not flagged", false, () -> looksLikeEcb(keystream(4, 16 * 50)));
        check("repeats must line up on block boundaries", false, () -> {
            byte[] block = keystream(5, 16);
            return looksLikeEcb(concat(block, keystream(6, 1), block, keystream(7, 15)));
        });
    }

    interface Check { Object get() throws Exception; }

    static void check(String name, Object expected, Check actual) {
        try {
            Object got = actual.get();
            System.out.println(Objects.equals(expected, got) ? "PASS " + name : "FAIL " + name + ": expected <" + expected + "> but was <" + got + ">");
        } catch (Exception e) {
            System.out.println("FAIL " + name + ": threw " + e);
        }
    }
    // END CHECKS
}
