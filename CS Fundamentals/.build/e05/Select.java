import java.util.*;
import java.util.function.IntBinaryOperator;

// Quickselect: the k-th smallest (0-based) without sorting. Partition as in L18, then keep ONE side.
public class Select {
    static long compares = 0;

    static void swap(int[] a, int i, int j) { int t = a[i]; a[i] = a[j]; a[j] = t; }

    static int partition(int[] a, int lo, int hi) {         // Lomuto, pivot at a[hi]
        int pivot = a[hi], i = lo;
        for (int j = lo; j < hi; j++) { compares++; if (a[j] < pivot) { swap(a, i, j); i++; } }
        swap(a, i, hi);
        return i;
    }

    // pick(lo, hi) chooses the pivot's index; it's swapped to hi, then we partition.
    static int select(int[] a, int k, IntBinaryOperator pick) {
        int lo = 0, hi = a.length - 1;
        while (lo < hi) {
            swap(a, pick.applyAsInt(lo, hi), hi);
            int j = partition(a, lo, hi);
            if (k == j) return a[j];
            if (k < j) hi = j - 1;                            // the answer is left of the pivot
            else lo = j + 1;                                  // ...or right of it
        }
        return a[lo];
    }

    public static void main(String[] args) {
        Random rnd = new Random(5);
        Map<String, IntBinaryOperator> strategies = new LinkedHashMap<>();
        strategies.put("last", (lo, hi) -> hi);
        strategies.put("random", (lo, hi) -> lo + rnd.nextInt(hi - lo + 1));
        System.out.println("compares / n to find the median");
        System.out.println("n        last+sorted  last+shuffled  random+sorted  random+shuffled");
        for (int n : new int[] {2_000, 4_000, 8_000, 16_000}) {
            int[] sorted = new int[n];
            for (int i = 0; i < n; i++) sorted[i] = i;
            int[] shuffled = sorted.clone();
            for (int i = n - 1; i >= 1; i--) swap(shuffled, i, rnd.nextInt(i + 1));   // Fisher–Yates
            List<String> cells = new ArrayList<>();
            for (IntBinaryOperator pick : strategies.values())
                for (int[] input : List.of(sorted, shuffled)) {
                    compares = 0;
                    int got = select(input.clone(), n / 2, pick);
                    if (got != n / 2) throw new IllegalStateException("wrong answer " + got);   // the median of 0..n-1 is n/2
                    cells.add(String.format("%.1f", (double) compares / n));
                }
            System.out.println(String.format("%-8d %11s  %13s  %13s  %15s", n, cells.get(0), cells.get(1), cells.get(2), cells.get(3)));
        }
    }
}
