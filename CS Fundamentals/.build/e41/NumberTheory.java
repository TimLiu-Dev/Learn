import java.math.BigInteger;
import java.util.*;
import static java.math.BigInteger.*;

public class NumberTheory {
    static BigInteger big(long n) { return BigInteger.valueOf(n); }

    // Extended Euclid: {g, x, y} with a*x + b*y = g = gcd(a, b).
    static BigInteger[] egcd(BigInteger a, BigInteger b) {
        if (b.signum() == 0) return new BigInteger[] { a, ONE, ZERO };
        BigInteger[] r = egcd(b, a.mod(b));
        return new BigInteger[] { r[0], r[2], r[1].subtract(a.divide(b).multiply(r[2])) };
    }

    static BigInteger inverse(BigInteger a, BigInteger m) {
        BigInteger[] r = egcd(a, m);
        if (!r[0].equals(ONE)) throw new IllegalArgumentException(a + " has no inverse mod " + m);
        return r[1].mod(m);                               // x may be negative: bring it into 0..m-1
    }

    static long mults = 0;
    // Square-and-multiply: one squaring per bit of e, one extra multiply per 1 bit.
    static BigInteger power(BigInteger b, BigInteger e, BigInteger m) {
        BigInteger result = ONE, base = b.mod(m);
        for (int i = 0; i < e.bitLength(); i++) {
            if (e.testBit(i)) { result = result.multiply(base).mod(m); mults++; }
            base = base.multiply(base).mod(m); mults++;
        }
        return result;
    }

    static boolean fermat(BigInteger n, BigInteger a) { return power(a, n.subtract(ONE), n).equals(ONE); }

    // One Miller-Rabin round: n - 1 = 2^s * r with r odd. true = "n may be prime", false = "n is composite".
    static boolean millerRabin(BigInteger n, BigInteger a) {
        BigInteger nm1 = n.subtract(ONE);
        int s = nm1.getLowestSetBit();
        BigInteger y = power(a, nm1.shiftRight(s), n);
        if (y.equals(ONE) || y.equals(nm1)) return true;
        for (int i = 0; i < s - 1; i++) {
            y = y.multiply(y).mod(n);
            if (y.equals(nm1)) return true;
        }
        return false;                                     // a is a witness: n is certainly composite
    }

    static boolean isProbablePrime(BigInteger n, int rounds, Random rnd) {
        if (n.compareTo(big(4)) < 0) return n.equals(TWO) || n.equals(big(3));
        if (!n.testBit(0)) return false;
        for (int i = 0; i < rounds; i++) {
            BigInteger a;
            do a = new BigInteger(n.bitLength(), rnd); while (a.compareTo(TWO) < 0 || a.compareTo(n.subtract(TWO)) > 0);
            if (!millerRabin(n, a)) return false;
        }
        return true;
    }

    public static void main(String[] args) {
        BigInteger[] r = egcd(big(240), big(46));
        System.out.println("egcd(240, 46) = " + r[0] + " = 240*(" + r[1] + ") + 46*(" + r[2] + ")");
        System.out.println("inverse of 17 mod 3120 = " + inverse(big(17), big(3120)) + ", and 17*2753 mod 3120 = " + big(17 * 2753).mod(big(3120)));
        try { inverse(big(6), big(9)); } catch (IllegalArgumentException e) { System.out.println("inverse(6, 9): " + e.getMessage()); }

        BigInteger e = TWO.pow(64).subtract(ONE), m = big(1_000_000_007);
        mults = 0;
        BigInteger p = power(big(3), e, m);
        System.out.println("3^(2^64-1) mod 1e9+7 = " + p + " in " + mults + " multiplications; BigInteger.modPow agrees: " + p.equals(big(3).modPow(e, m)));

        BigInteger carmichael = big(561);                 // 3 * 11 * 17
        int coprime = 0, fooledF = 0, fooledMr = 0;
        for (long a = 2; a <= 560; a++) {
            if (!big(a).gcd(carmichael).equals(ONE)) continue;
            coprime++;
            if (fermat(carmichael, big(a))) fooledF++;
            if (millerRabin(carmichael, big(a))) fooledMr++;
        }
        System.out.println("561: Fermat fooled by " + fooledF + " of " + coprime + " coprime bases; Miller-Rabin fooled by " + fooledMr);
        List<BigInteger> liars = new ArrayList<>();
        for (long a = 1; a <= 90; a++) if (millerRabin(big(91), big(a))) liars.add(big(a));
        System.out.println("strong liars for 91: " + liars.size() + " -> " + liars);

        double worst = 0; long worstN = 0;
        for (long n = 15; n <= 3001; n += 2) {
            BigInteger bn = big(n);
            if (bn.isProbablePrime(50)) continue;
            int count = 0;
            for (long a = 1; a < n; a++) if (millerRabin(bn, big(a))) count++;
            double ratio = (double) count / (n - 1);
            if (ratio > worst) { worst = ratio; worstN = n; }
        }
        System.out.println(String.format("odd composites 15..3001: worst liar fraction %.4f (n = %d), bound 0.25", worst, worstN));

        Random rnd = new Random(41);
        int mine = 0, jdk = 0;
        for (long n = 2; n <= 100_000; n++) {
            if (isProbablePrime(big(n), 10, rnd)) mine++;
            if (big(n).isProbablePrime(50)) jdk++;
        }
        System.out.println("primes below 100,000: mine " + mine + ", BigInteger.isProbablePrime " + jdk);
    }
}
