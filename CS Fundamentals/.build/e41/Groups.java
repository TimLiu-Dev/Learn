import java.math.BigInteger;
import java.security.MessageDigest;
import java.util.*;

// TOY parameters throughout: small enough to break on purpose. Never use them for real.
public class Groups {
    static long mulmod(long a, long b, long m) { return a * b % m; }    // safe while m < 2^31
    static long powmod(long b, long e, long m) {
        long r = 1, x = b % m, k = e;
        while (k > 0) { if ((k & 1) == 1) r = mulmod(r, x, m); x = mulmod(x, x, m); k >>= 1; }
        return r;
    }

    // A safe prime p = 2q + 1; g = 4 is a square, so it generates the subgroup of prime order q.
    static long[] safePrime(int bits, Random rnd) {
        while (true) {
            BigInteger q = BigInteger.probablePrime(bits - 1, rnd);
            BigInteger p = q.shiftLeft(1).add(BigInteger.ONE);
            if (p.isProbablePrime(50)) return new long[] { p.longValue(), q.longValue() };
        }
    }

    static long bruteLog(long g, long h, long p) {                  // try g^0, g^1, g^2, ...
        long v = 1, x = 0;
        while (v != h) { v = mulmod(v, g, p); x++; }
        return x;
    }

    static long steps = 0;
    static long bsgs(long g, long h, long p, long q) {              // baby step, giant step: ~2*sqrt(q) steps
        long m = (long) Math.ceil(Math.sqrt(q));
        Map<Long, Long> table = new HashMap<>();
        long v = 1;
        for (long j = 0; j < m; j++) { table.putIfAbsent(v, j); v = mulmod(v, g, p); steps++; }   // baby steps: g^j
        long giant = powmod(powmod(g, m, p), q - 1, p);             // g^(-m), since g^q = 1
        long y = h;
        for (long i = 0; i < m; i++) {
            steps++;
            Long j = table.get(y);
            if (j != null) return i * m + j;                        // h * g^(-im) = g^j  =>  x = im + j
            y = mulmod(y, giant, p);
        }
        throw new IllegalStateException("no log");
    }

    // The curve y^2 = x^3 + 3x + 2 over F_97. null is the point at infinity, O.
    static final long P = 97, A = 3, B = 2;
    record Pt(long x, long y) { public String toString() { return "(" + x + ", " + y + ")"; } }
    static String show(Pt pt) { return pt == null ? "O" : pt.toString(); }
    static long inv(long a) { return powmod(Math.floorMod(a, P), P - 2, P); }   // Fermat: a^(p-2) = a^-1 mod p
    static Pt add(Pt p1, Pt p2) {
        if (p1 == null) return p2;
        if (p2 == null) return p1;
        if (p1.x() == p2.x() && Math.floorMod(p1.y() + p2.y(), P) == 0) return null;   // P + (-P) = O
        long s = p1.equals(p2) ? Math.floorMod(3 * p1.x() * p1.x() + A, P) * inv(2 * p1.y()) % P   // tangent
                               : Math.floorMod(p2.y() - p1.y(), P) * inv(p2.x() - p1.x()) % P;     // chord
        long x3 = Math.floorMod(s * s - p1.x() - p2.x(), P);
        return new Pt(x3, Math.floorMod(s * (p1.x() - x3) - p1.y(), P));
    }
    static Pt times(long k, Pt pt) {                                // double-and-add: square-and-multiply again
        Pt r = null, x = pt; long n = k;
        while (n > 0) { if ((n & 1) == 1) r = add(r, x); x = add(x, x); n >>= 1; }
        return r;
    }

    static long randBelow(Random rnd, long bound) { return (rnd.nextLong() & Long.MAX_VALUE) % bound; }

    public static void main(String[] args) throws Exception {
        Random rnd = new Random(41);
        long[] pq = safePrime(31, rnd); long p = pq[0], q = pq[1], g = 4;
        long a = 1 + randBelow(rnd, q - 1), b = 1 + randBelow(rnd, q - 1);
        long ga = powmod(g, a, p), gb = powmod(g, b, p);
        System.out.println("DH over p = " + p + ": Alice sends " + ga + ", Bob sends " + gb + ", shared " + powmod(gb, a, p) + " and " + powmod(ga, b, p));

        System.out.println("discrete log of Alice's value, group order q = " + q + " (" + (64 - Long.numberOfLeadingZeros(q)) + " bits):");
        steps = 0; long x = bsgs(g, ga, p, q);
        System.out.println("  baby-step giant-step: x = " + x + " in " + steps + " steps; equals Alice's secret: " + (x == a));
        for (int bits : List.of(16, 20, 24)) {
            long[] gp = safePrime(bits, rnd); long pp = gp[0], qq = gp[1];
            long secret = 1 + randBelow(rnd, qq - 1), h = powmod(g, secret, pp);
            steps = 0; long viaBsgs = bsgs(g, h, pp, qq);
            System.out.println(String.format("  %2d-bit group: brute force %,d steps, BSGS %,d steps, same answer: %b",
                bits, bruteLog(g, h, pp), steps, viaBsgs == bruteLog(g, h, pp)));
        }

        List<Pt> points = new ArrayList<>(); points.add(null);
        for (long x0 = 0; x0 < P; x0++)
            for (long y0 = 0; y0 < P; y0++)
                if (Math.floorMod(y0 * y0 - (x0 * x0 * x0 + A * x0 + B), P) == 0) points.add(new Pt(x0, y0));
        System.out.println("curve y^2 = x^3 + 3x + 2 over F_97 has " + points.size() + " points (Hasse: within 2*sqrt(97) of 98)");
        Pt gen = points.get(1);                                     // 103 is prime: any point but O generates
        long order = 1; while (times(order, gen) != null) order++;
        System.out.println("G = " + gen + " has order " + order + "; 2G = " + show(add(gen, gen)) + ", G + 2G = " + show(add(gen, add(gen, gen)))
            + ", G + (-G) = " + show(add(gen, new Pt(gen.x(), P - gen.y()))));
        long ea = 1 + rnd.nextInt((int) order - 1), eb = 1 + rnd.nextInt((int) order - 1);
        System.out.println("ECDH: a(bG) = " + show(times(ea, times(eb, gen))) + ", b(aG) = " + show(times(eb, times(ea, gen))));

        MessageDigest sha = MessageDigest.getInstance("SHA-256");
        for (int bits : List.of(16, 20, 24, 28)) {
            List<Integer> draws = new ArrayList<>();
            for (int trial = 0; trial < 101; trial++) {
                Set<Integer> seen = new HashSet<>(); int n = 0;
                while (true) {
                    n++;
                    byte[] d = sha.digest(Long.toString(rnd.nextLong()).getBytes());
                    int t = ((d[0] & 0xff) << 24 | (d[1] & 0xff) << 16 | (d[2] & 0xff) << 8 | (d[3] & 0xff)) >>> (32 - bits);
                    if (!seen.add(t)) break;
                }
                draws.add(n);
            }
            Collections.sort(draws);
            System.out.println(String.format("SHA-256 cut to %d bits: median %,d hashes to a collision; sqrt(2 ln2 N) = %,.0f",
                bits, draws.get(50), Math.sqrt(2 * Math.log(2.0) * (1L << bits))));
        }
    }
}
