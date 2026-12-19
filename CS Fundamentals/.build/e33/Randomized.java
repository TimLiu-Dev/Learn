import java.util.Arrays;
import java.util.Random;

public class Randomized {
    static long comparisons = 0;

    // Quicksort that counts comparisons with the pivot. rnd == null always uses the first element.
    static void quicksort(int[] a, int lo, int hi, Random rnd) {
        if (hi - lo < 1) return;
        int p = rnd != null ? lo + rnd.nextInt(hi - lo + 1) : lo;
        swap(a, p, hi);                                          // pivot to the end
        int store = lo;
        for (int i = lo; i < hi; i++) {
            comparisons++;
            if (a[i] < a[hi]) swap(a, i, store++);
        }
        swap(a, store, hi);
        quicksort(a, lo, store - 1, rnd);
        quicksort(a, store + 1, hi, rnd);
    }

    static void swap(int[] a, int i, int j) { int t = a[i]; a[i] = a[j]; a[j] = t; }

    static double expected(int n) {                              // 2(n+1)H_n - 4n
        double h = 0;
        for (int k = 1; k <= n; k++) h += 1.0 / k;
        return 2.0 * (n + 1) * h - 4.0 * n;
    }

    static int[] shuffled(int n, Random rnd) {
        int[] a = new int[n];
        for (int i = 0; i < n; i++) a[i] = i;
        for (int i = n - 1; i >= 1; i--) swap(a, i, rnd.nextInt(i + 1));
        return a;
    }

    // Freivalds: is A·B = C? Multiply both sides by a random 0/1 vector r and compare A(Br) with Cr.
    static long[] mulVec(long[][] m, long[] v) {
        long[] out = new long[m.length];
        for (int i = 0; i < m.length; i++)
            for (int j = 0; j < v.length; j++) out[i] += m[i][j] * v[j];
        return out;
    }

    static boolean freivalds(long[][] a, long[][] b, long[][] c, Random rnd) {
        long[] r = new long[a.length];
        for (int i = 0; i < r.length; i++) r[i] = rnd.nextInt(2);
        return Arrays.equals(mulVec(a, mulVec(b, r)), mulVec(c, r));
    }

    public static void main(String[] args) {
        Random rnd = new Random(33);
        System.out.println("randomised quicksort: average comparisons vs the proven expectation 2(n+1)H_n - 4n");
        int[][] runs = {{10, 10_000}, {1000, 1000}, {100_000, 20}};
        for (int[] run : runs) {
            int n = run[0], trials = run[1];
            long sum = 0, lo = Long.MAX_VALUE, hi = 0;
            for (int t = 0; t < trials; t++) {
                comparisons = 0;
                quicksort(shuffled(n, rnd), 0, n - 1, rnd);
                sum += comparisons; lo = Math.min(lo, comparisons); hi = Math.max(hi, comparisons);
            }
            System.out.println(String.format("  n=%-6d %5d runs  average %11.1f  expected %11.1f  fewest %d, most %d",
                n, trials, (double) sum / trials, expected(n), lo, hi));
        }
        comparisons = 0;
        int[] sorted = new int[2000];
        for (int i = 0; i < 2000; i++) sorted[i] = i;
        quicksort(sorted, 0, 1999, null);
        System.out.println("first-element pivot, sorted input, n=2000: " + comparisons + " comparisons = n(n-1)/2");

        int n = 200;
        long[][] a = new long[n][n], b = new long[n][n], c = new long[n][n];
        for (long[] row : a) for (int j = 0; j < n; j++) row[j] = rnd.nextInt(10);
        for (long[] row : b) for (int j = 0; j < n; j++) row[j] = rnd.nextInt(10);
        for (int i = 0; i < n; i++)
            for (int j = 0; j < n; j++)
                for (int k = 0; k < n; k++) c[i][j] += a[i][k] * b[k][j];
        long[][] wrong = new long[n][];
        for (int i = 0; i < n; i++) wrong[i] = c[i].clone();
        wrong[123][45] += 1;
        int trials = 2000;
        System.out.println("Freivalds, n = " + n + ": 3n^2 = " + 3 * n * n + " multiplications per trial, n^3 = " + n * n * n + " to recompute A·B");
        int accepted = 0, caught = 0;
        for (int t = 0; t < trials; t++) if (freivalds(a, b, c, rnd)) accepted++;
        for (int t = 0; t < trials; t++) if (!freivalds(a, b, wrong, rnd)) caught++;
        System.out.println("  correct C: accepted in " + accepted + " of " + trials + " trials");
        System.out.println("  C with one wrong entry: caught in " + caught + " of " + trials + " trials");
    }
}
