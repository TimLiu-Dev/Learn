import java.util.*;

public class Practice {
    static final long P = 97, A = 3, B = 2;
    record Pt(long x, long y) {}

    static long inv(long a) {                          // a^(P-2) mod P is a^-1 (Fermat)
        long r = 1, b = Math.floorMod(a, P);
        for (long e = P - 2; e > 0; e >>= 1) { if ((e & 1) == 1) r = r * b % P; b = b * b % P; }
        return r;
    }

    static Pt add(Pt p, Pt q) {
        throw new UnsupportedOperationException("TODO: O cases, P + (-P), tangent if p equals q, else chord");
    }

    static Pt times(long k, Pt p) {
        throw new UnsupportedOperationException("TODO: double-and-add over the bits of k");
    }

    // CHECKS
    static final Pt G = new Pt(0, 14);
    static boolean onCurve(Pt p) { return Math.floorMod(p.y() * p.y() - (p.x() * p.x() * p.x() + A * p.x() + B), P) == 0; }

    public static void main(String[] args) {
        check("O is the zero, and P plus minus P is O", "true true true",
            () -> G.equals(add(null, G)) + " " + G.equals(add(G, null)) + " " + (add(G, new Pt(0, 83)) == null));
        check("doubling uses the tangent", new Pt(86, 53), () -> add(G, G));
        check("adding different points uses the chord", new Pt(38, 59), () -> add(G, new Pt(86, 53)));
        check("every multiple stays on the curve, and 103 G is O", "true", () -> {
            for (long k = 1; k <= 102; k++) { Pt p = times(k, G); if (p == null || !onCurve(p)) return "false at " + k; }
            return String.valueOf(times(103, G) == null);
        });
        check("ECDH, a(bG) equals b(aG)", "true true", () -> times(29, times(71, G)).equals(times(71, times(29, G)))
            + " " + add(add(G, G), add(G, G)).equals(times(4, G)));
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
