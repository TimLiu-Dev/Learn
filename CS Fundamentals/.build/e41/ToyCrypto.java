import java.math.BigInteger;
import java.util.*;
import static java.math.BigInteger.*;

// TOY cryptography for learning. Small keys, no padding, home-made primitives. Never use any of it for real.
public class ToyCrypto {
    static BigInteger power(BigInteger b, BigInteger e, BigInteger m) {
        BigInteger r = ONE, x = b.mod(m);
        for (int i = 0; i < e.bitLength(); i++) { if (e.testBit(i)) r = r.multiply(x).mod(m); x = x.multiply(x).mod(m); }
        return r;
    }

    static BigInteger[] egcd(BigInteger a, BigInteger b) {
        if (b.signum() == 0) return new BigInteger[] { a, ONE, ZERO };
        BigInteger[] r = egcd(b, a.mod(b));
        return new BigInteger[] { r[0], r[2], r[1].subtract(a.divide(b).multiply(r[2])) };
    }

    static BigInteger inverse(BigInteger a, BigInteger m) {
        BigInteger[] r = egcd(a, m);
        if (!r[0].equals(ONE)) throw new IllegalArgumentException("no inverse");
        return r[1].mod(m);
    }

    static boolean witness(BigInteger n, BigInteger a) {      // true: a proves n composite
        BigInteger nm1 = n.subtract(ONE);
        int s = nm1.getLowestSetBit();
        BigInteger y = power(a, nm1.shiftRight(s), n);
        if (y.equals(ONE) || y.equals(nm1)) return false;
        for (int i = 0; i < s - 1; i++) { y = y.multiply(y).mod(n); if (y.equals(nm1)) return false; }
        return true;
    }

    static boolean probablyPrime(BigInteger n, Random rnd) {
        if (n.compareTo(BigInteger.valueOf(4)) < 0) return n.equals(TWO) || n.equals(BigInteger.valueOf(3));
        if (!n.testBit(0)) return false;
        for (int i = 0; i < 20; i++) {
            BigInteger a;
            do a = new BigInteger(n.bitLength(), rnd); while (a.compareTo(TWO) < 0 || a.compareTo(n.subtract(TWO)) > 0);
            if (witness(n, a)) return false;
        }
        return true;
    }

    static BigInteger randomPrime(int bits, Random rnd) {
        while (true) {
            BigInteger c = new BigInteger(bits, rnd).setBit(bits - 1).setBit(0);   // top bit set: really `bits` long
            if (probablyPrime(c, rnd)) return c;
        }
    }

    static final BigInteger E = BigInteger.valueOf(65537);

    record Rsa(BigInteger n, BigInteger e, BigInteger d) {
        static Rsa fromPrimes(BigInteger p, BigInteger q) {
            return new Rsa(p.multiply(q), E, inverse(E, p.subtract(ONE).multiply(q.subtract(ONE))));
        }
        BigInteger encrypt(BigInteger m) { return power(m, e, n); }
        BigInteger decrypt(BigInteger c) { return power(c, d, n); }
    }

    static BigInteger primeFor(Random rnd) {                  // a 64-bit prime with gcd(e, p-1) = 1
        while (true) { BigInteger p = randomPrime(64, rnd); if (p.subtract(ONE).gcd(E).equals(ONE)) return p; }
    }

    static int steps;
    static BigInteger bsgs(BigInteger g, BigInteger h, BigInteger p, BigInteger q) {
        BigInteger m = q.sqrt().add(ONE);
        Map<BigInteger, BigInteger> table = new HashMap<>();
        BigInteger v = ONE; steps = 0;
        for (BigInteger j = ZERO; j.compareTo(m) < 0; j = j.add(ONE)) { table.putIfAbsent(v, j); v = v.multiply(g).mod(p); steps++; }
        BigInteger giant = power(power(g, m, p), q.subtract(ONE), p);   // g^(-m)
        BigInteger y = h;
        for (BigInteger i = ZERO; i.compareTo(m) < 0; i = i.add(ONE)) {
            steps++;
            BigInteger j = table.get(y);
            if (j != null) return i.multiply(m).add(j);
            y = y.multiply(giant).mod(p);
        }
        throw new IllegalStateException("no log");
    }

    public static void main(String[] args) {
        Random rnd = new Random(41);

        // 1. Toy RSA from your own parts, checked against the JDK.
        Rsa key = Rsa.fromPrimes(primeFor(rnd), primeFor(rnd));
        boolean ok = true, agree = true;
        for (int i = 0; i < 1000; i++) { BigInteger m = new BigInteger(100, rnd); ok &= key.decrypt(key.encrypt(m)).equals(m); }
        for (int i = 0; i < 1000; i++) { BigInteger n = new BigInteger(40, rnd); agree &= probablyPrime(n, rnd) == n.isProbablePrime(50); }
        System.out.println("toy RSA: " + key.n().bitLength() + "-bit n, 1000 round trips ok: " + ok + "; my Miller-Rabin agrees with the JDK on 1000 numbers: " + agree);

        // 2. Toy Diffie-Hellman in a 40-bit safe-prime group.
        BigInteger q, p;
        do { q = randomPrime(39, rnd); p = q.shiftLeft(1).add(ONE); } while (!probablyPrime(p, rnd));
        BigInteger g = BigInteger.valueOf(4);
        BigInteger a = new BigInteger(38, rnd).add(ONE), b = new BigInteger(38, rnd).add(ONE);
        BigInteger ga = power(g, a, p), gb = power(g, b, p);
        System.out.println("toy DH: p = " + p + ", shared secrets agree: " + power(gb, a, p).equals(power(ga, b, p)));

        // 3. Attack: twelve devices made keys with a starved random generator. The first prime
        //    came from a generator seeded with one of only 16 values; the second was fine.
        List<Rsa> keys = new ArrayList<>();
        for (int i = 0; i < 12; i++) keys.add(Rsa.fromPrimes(primeFor(new Random(rnd.nextInt(16))), primeFor(rnd)));
        List<BigInteger> sent = new ArrayList<>();
        for (int i = 0; i < keys.size(); i++) sent.add(keys.get(i).encrypt(new BigInteger(1, ("hello device " + i).getBytes())));
        TreeMap<Integer, Rsa> broken = new TreeMap<>();
        for (int i = 0; i < keys.size(); i++)
            for (int j = i + 1; j < keys.size(); j++) {
                BigInteger f = keys.get(i).n().gcd(keys.get(j).n());
                if (!f.equals(ONE) && !f.equals(keys.get(i).n()))
                    for (int k : List.of(i, j)) broken.put(k, Rsa.fromPrimes(f, keys.get(k).n().divide(f)));
            }
        System.out.println("attack 1, gcd of every pair of 12 public moduli: factored keys " + broken.keySet());
        List<String> read = new ArrayList<>();
        broken.forEach((k, priv) -> read.add(new String(priv.decrypt(sent.get(k)).toByteArray())));
        System.out.println("  decrypted " + read.size() + " intercepted messages: " + String.join(" | ", read));

        // 4. Attack: the DH group is far too small. Baby-step giant-step finds Alice's secret.
        BigInteger found = bsgs(g, ga, p, q);
        System.out.println(String.format("attack 2, discrete log in the 40-bit group: a found in %,d steps (q is about %,.0f); eavesdropper's key matches: %b",
            steps, q.doubleValue(), power(gb, found, p).equals(power(gb, a, p))));
    }
}
