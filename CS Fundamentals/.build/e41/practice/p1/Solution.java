import java.math.BigInteger;
import java.util.*;

public class Practice {
    static Long inverse(long a, long m) {
        long oldR = a, r = m, oldX = 1, x = 0;            // invariant: a * oldX = oldR (mod m)
        while (r != 0) {
            long q = oldR / r, t = r;
            r = oldR - q * r; oldR = t;
            t = x; x = oldX - q * x; oldX = t;
        }
        return oldR == 1 ? Math.floorMod(oldX, m) : null;   // oldX may be negative
    }

    static long powMod(long b, long e, long m) {
        long result = 1, base = Math.floorMod(b, m);
        for (long k = e; k > 0; k >>= 1) {
            if ((k & 1) == 1) result = result * base % m;
            base = base * base % m;
        }
        return result;
    }

    // CHECKS
    public static void main(String[] args) {
        check("the RSA textbook inverse", 2753L, () -> inverse(17, 3120));
        check("the inverse is always in 0 until m", "5 6", () -> inverse(3, 7) + " " + inverse(2, 11));
        check("no inverse when gcd is not 1", null, () -> inverse(6, 9));
        check("inverse agrees with BigInteger on many inputs", "true", () -> {
            for (long a = 1; a <= 2000; a++)
                if (BigInteger.valueOf(a).modInverse(BigInteger.valueOf(1_000_003)).longValue() != inverse(a, 1_000_003)) return "false at " + a;
            return "true";
        });
        check("powMod agrees with BigInteger, including huge exponents", "true", () -> {
            long m = 2_147_483_647L;
            for (long e : new long[] { 0, 1, 2, 65537, Long.MAX_VALUE })
                if (BigInteger.valueOf(3).modPow(BigInteger.valueOf(e), BigInteger.valueOf(m)).longValue() != powMod(3, e, m)) return "false at " + e;
            return "true";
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
