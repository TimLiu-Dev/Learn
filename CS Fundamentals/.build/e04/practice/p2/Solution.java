import java.util.*;

public class Practice {
    static final class Fenwick {
        private final int n;
        private final long[] t;                              // t[0] is unused
        Fenwick(int n) { this.n = n; t = new long[n + 1]; }

        void add(int index, long delta) {                    // a[index] += delta
            for (int i = index + 1; i <= n; i += i & -i) t[i] += delta;   // every node whose range covers i
        }
        long prefixSum(int count) {                          // a[0] + … + a[count - 1]
            long s = 0;
            for (int i = count; i > 0; i -= i & -i) s += t[i];   // drop the lowest set bit each step
            return s;
        }
        long rangeSum(int from, int to) { return prefixSum(to) - prefixSum(from); }
    }

    // CHECKS
    public static void main(String[] args) {
        check("a single add shows up in later prefixes only", "0 5 5", () -> {
            Fenwick f = new Fenwick(8); f.add(3, 5);
            return f.prefixSum(3) + " " + f.prefixSum(4) + " " + f.prefixSum(8);
        });
        check("range sums after several adds", "9 6 0", () -> {
            Fenwick f = new Fenwick(10);
            f.add(0, 3); f.add(4, 7); f.add(9, -2); f.add(4, 1);
            return f.prefixSum(10) + " " + f.rangeSum(4, 10) + " " + f.rangeSum(1, 4);
        });
        check("the first and last slots work", "101 1", () -> {
            Fenwick f = new Fenwick(16); f.add(0, 1); f.add(15, 100);
            return f.prefixSum(16) + " " + f.prefixSum(1);
        });
        check("agrees with a plain array on random operations", true, () -> {
            Random rnd = new Random(48);
            int n = 37;
            Fenwick f = new Fenwick(n);
            long[] a = new long[n];
            for (int op = 0; op < 2000; op++) {
                if (rnd.nextBoolean()) {
                    int k = rnd.nextInt(n); long d = rnd.nextInt(101) - 50;
                    f.add(k, d); a[k] += d;
                } else {
                    int from = rnd.nextInt(n + 1), to = from + rnd.nextInt(n + 1 - from);
                    long expected = 0;
                    for (int k = from; k < to; k++) expected += a[k];
                    if (f.rangeSum(from, to) != expected) return "[" + from + ", " + to + ")";
                }
            }
            return true;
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
