import java.math.BigInteger;
import java.util.*;

public class Practice {
    record Key(BigInteger n, BigInteger d) {}

    static Key keyFrom(BigInteger p, BigInteger q, BigInteger e) {
        throw new UnsupportedOperationException("TODO: n = pq, d = e^-1 mod (p-1)(q-1)");
    }

    static BigInteger encrypt(BigInteger m, BigInteger e, BigInteger n) {
        throw new UnsupportedOperationException("TODO: m^e mod n");
    }

    static BigInteger decrypt(BigInteger c, BigInteger d, BigInteger n) {
        throw new UnsupportedOperationException("TODO: c^d mod n");
    }

    static BigInteger forge(BigInteger c, BigInteger k, BigInteger e, BigInteger n) {
        throw new UnsupportedOperationException("TODO: a ciphertext of k*m, from c alone");
    }

    // CHECKS
    static BigInteger b(long x) { return BigInteger.valueOf(x); }

    public static void main(String[] args) {
        BigInteger e = b(17);
        check("the textbook key", new Key(b(3233), b(2753)), () -> keyFrom(b(61), b(53), e));
        check("e times d is 1 mod phi", BigInteger.ONE, () -> b(65537).multiply(keyFrom(b(1009), b(2003), b(65537)).d()).mod(b(1008 * 2002)));
        check("decrypt undoes encrypt for every small message", "true", () -> {
            Key k = keyFrom(b(61), b(53), e);
            for (long m = 0; m < 3233; m++) if (!decrypt(encrypt(b(m), e, k.n()), k.d(), k.n()).equals(b(m))) return "false at " + m;
            return "true";
        });
        check("65 encrypts to 2790", b(2790), () -> encrypt(b(65), e, b(3233)));
        check("a forged ciphertext decrypts to k times m", "130 650", () -> {
            Key k = keyFrom(b(61), b(53), e);
            BigInteger c = encrypt(b(65), e, k.n());
            return decrypt(forge(c, b(2), e, k.n()), k.d(), k.n()) + " " + decrypt(forge(c, b(10), e, k.n()), k.d(), k.n());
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
