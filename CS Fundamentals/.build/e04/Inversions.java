// Count inversions (pairs i < j with a[i] > a[j]) in O(n log n) with a Fenwick tree of counts.
import java.util.*;

public class Inversions {
    static final class Fenwick {
        private final int n; private final long[] t;
        Fenwick(int n) { this.n = n; t = new long[n + 1]; }
        void add(int index, long delta) { for (int i = index + 1; i <= n; i += i & -i) t[i] += delta; }
        long prefixSum(int count) { long s = 0; for (int i = count; i > 0; i -= i & -i) s += t[i]; return s; }
    }

    static long inversions(int[] a) {
        int[] sorted = Arrays.stream(a).distinct().sorted().toArray();   // compress values to ranks 0 until k
        Fenwick f = new Fenwick(sorted.length);
        long inv = 0;
        for (int seen = 0; seen < a.length; seen++) {
            int r = Arrays.binarySearch(sorted, a[seen]);    // L18
            inv += seen - f.prefixSum(r + 1);               // earlier values that are bigger than a[seen]
            f.add(r, 1);
        }
        return inv;
    }

    static long bruteInversions(int[] a) {
        long inv = 0;
        for (int i = 0; i < a.length; i++) for (int j = i + 1; j < a.length; j++) if (a[i] > a[j]) inv++;
        return inv;
    }

    public static void main(String[] args) {
        System.out.println(inversions(new int[]{3, 1, 2}));         // (3,1) and (3,2)
        System.out.println(inversions(new int[]{5, 4, 3, 2, 1}));   // every pair: 10
        System.out.println(inversions(new int[]{2, 2, 1}));         // equal values aren't inversions: 2
        Random rnd = new Random(7);
        for (int t = 0; t < 1000; t++) {
            int[] a = new int[rnd.nextInt(0, 30)];
            for (int i = 0; i < a.length; i++) a[i] = rnd.nextInt(-5, 6);
            if (inversions(a) != bruteInversions(a)) throw new AssertionError(Arrays.toString(a));
        }
        System.out.println("1,000 random arrays agree with the O(n²) count");
        int[] big = new int[20_000];
        for (int i = 0; i < big.length; i++) big[i] = rnd.nextInt();
        long t0 = System.nanoTime(); long x = bruteInversions(big); double tb = (System.nanoTime() - t0) / 1e6;
        t0 = System.nanoTime(); long y = inversions(big); double tf = (System.nanoTime() - t0) / 1e6;
        if (x != y) throw new AssertionError();
        System.out.printf("n = 20,000: %d inversions; brute %.0f ms, Fenwick %.1f ms%n", y, tb, tf);
    }
}
