import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.function.IntPredicate;

public class Algorithms {
    record C(double re, double im) {
        C plus(C o) { return new C(re + o.re, im + o.im); }
        C times(C o) { return new C(re * o.re - im * o.im, re * o.im + im * o.re); }
        C times(double k) { return new C(re * k, im * k); }
        double abs2() { return re * re + im * im; }
    }
    static final C R = new C(1 / Math.sqrt(2.0), 0);
    static final C[] H = {R, R, R, R.times(-1.0)};

    static final class State {
        final int n;
        final C[] a;
        State(int n) { this.n = n; a = new C[1 << n]; for (int i = 0; i < a.length; i++) a[i] = new C(i == 0 ? 1 : 0, 0); }
        void apply(C[] g, int k) {
            int bit = 1 << k;
            for (int i = 0; i < a.length; i++) if ((i & bit) == 0) {
                C x = a[i], y = a[i | bit];
                a[i] = g[0].times(x).plus(g[1].times(y));
                a[i | bit] = g[2].times(x).plus(g[3].times(y));
            }
        }
        void hAll() { for (int k = 0; k < n; k++) apply(H, k); }
        // A phase oracle: one query to f flips the sign of every basis state x with f(x) = 1.
        void oracle(IntPredicate f) { for (int x = 0; x < a.length; x++) if (f.test(x)) a[x] = a[x].times(-1.0); }
        void diffuse() { hAll(); for (int x = 1; x < a.length; x++) a[x] = a[x].times(-1.0); hAll(); }   // 2|s><s| - I
    }

    static String p(double x) { return String.format(Locale.ROOT, "%.4f", Math.round(x * Math.pow(10.0, 4)) / Math.pow(10.0, 4)); }

    public static void main(String[] args) {
        System.out.println("1. Deutsch-Jozsa, n = 4: is f constant or balanced? One query.");
        Map<String, IntPredicate> fs = new LinkedHashMap<>();
        fs.put("constant 0", x -> false); fs.put("constant 1", x -> true);
        fs.put("lowest bit", x -> (x & 1) == 1); fs.put("top bit", x -> x >= 8);
        fs.put("parity", x -> Integer.bitCount(x) % 2 == 1);
        for (Map.Entry<String, IntPredicate> e : fs.entrySet()) {
            State s = new State(4); s.hAll(); s.oracle(e.getValue()); s.hAll();
            StringBuilder table = new StringBuilder();
            for (int x = 0; x < 16; x++) table.append(e.getValue().test(x) ? "1" : "0");
            System.out.println(String.format("%-11s", e.getKey()) + " f = " + table + "  P(|0000>) = " + p(s.a[0].abs2()) + "  -> " + (s.a[0].abs2() > 0.5 ? "constant" : "balanced"));
        }
        System.out.println("a deterministic classical check needs up to 2^3 + 1 = 9 queries");

        System.out.println("2. Grover, n = 4 (N = 16), marked item 11: probability of measuring it");
        double theta = Math.asin(1 / Math.sqrt(16.0));
        State s = new State(4); s.hAll();
        for (int k = 0; k <= 6; k++) {
            System.out.println("after " + k + " iterations: " + p(s.a[11].abs2()) + "   formula sin^2((2k+1)theta) = " + p(Math.pow(Math.sin((2 * k + 1) * theta), 2)));
            s.oracle(x -> x == 11);                                 // mark: flip the sign of |1011>
            s.diffuse();
        }

        System.out.println("3. Queries to find 1 marked item among N");
        System.out.println("   n       N  Grover  P(success)  classical average (N+1)/2");
        for (int n = 2; n <= 12; n += 2) {
            int big = 1 << n, k = (int) Math.floor(Math.PI / 4 * Math.sqrt(big)), m = big / 3;
            State g = new State(n); g.hAll();
            for (int r = 0; r < k; r++) { g.oracle(x -> x == m); g.diffuse(); }
            System.out.println(String.format(Locale.ROOT, "%4d %7d %7d  %10s  %10.1f", n, big, k, p(g.a[m].abs2()), (big + 1) / 2.0));
        }
    }
}
