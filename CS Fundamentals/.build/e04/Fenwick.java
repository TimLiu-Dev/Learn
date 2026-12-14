// Fenwick tree (binary indexed tree): prefix sums of an array that keeps changing.
// Both operations walk O(log n) indices, steered by the lowest set bit, i & -i (L48).
import java.util.*;

public class Fenwick {
    final int n;
    private final long[] t;                                  // 1-based: t[i] holds the sum of a(i - lowbit(i), i]
    Fenwick(int n) { this.n = n; t = new long[n + 1]; }

    void add(int index, long delta) {                        // a[index] += delta, index 0-based
        for (int i = index + 1; i <= n; i += i & -i) t[i] += delta;   // climb to every node whose range covers i
    }
    long prefixSum(int count) {                              // a[0] + … + a[count - 1]
        long s = 0;
        for (int i = count; i > 0; i -= i & -i) s += t[i];   // strip the lowest bit: jump to the previous range
        return s;
    }
    long rangeSum(int from, int to) { return prefixSum(to) - prefixSum(from); }   // [from, to), as in L50

    static String bits(int i) { return String.format("%5s", Integer.toBinaryString(i)).replace(' ', '0'); }

    public static void main(String[] args) {
        System.out.println(" i  binary    lowbit  t[i] covers");
        for (int i = 1; i <= 12; i++) {
            int low = i & -i;
            System.out.printf("%2d  %s  %8d  a[%d..%d]%n", i, bits(i), low, i - low, i - 1);
        }
        List<Integer> down = new ArrayList<>();
        for (int i = 13; i > 0; i -= i & -i) down.add(i);
        System.out.println("prefixSum(13) reads t" + down);
        List<Integer> up = new ArrayList<>();
        for (int i = 6; i <= 16; i += i & -i) up.add(i);
        System.out.println("add(index 5) updates t" + up + " (n = 16)");

        Random rnd = new Random(48);
        int n = 1000;
        Fenwick f = new Fenwick(n);
        long[] a = new long[n];
        for (int op = 0; op < 100_000; op++) {
            if (rnd.nextBoolean()) {
                int k = rnd.nextInt(n); long d = rnd.nextLong(-100, 101);
                f.add(k, d); a[k] += d;
            } else {
                int from = rnd.nextInt(0, n + 1), to = rnd.nextInt(from, n + 1);
                long s = 0;
                for (int k = from; k < to; k++) s += a[k];
                if (f.rangeSum(from, to) != s) throw new AssertionError("range [" + from + ", " + to + ")");
            }
        }
        System.out.println("100,000 random adds and range sums agree with a plain array");
    }
}
