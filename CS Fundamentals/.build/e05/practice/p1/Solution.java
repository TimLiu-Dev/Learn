import java.util.*;

public class Practice {
    static void swap(int[] a, int i, int j) { int t = a[i]; a[i] = a[j]; a[j] = t; }

    // Lomuto partition around a[hi]; returns the pivot's final index.
    static int partition(int[] a, int lo, int hi) {
        int pivot = a[hi], i = lo;
        for (int j = lo; j < hi; j++) if (a[j] < pivot) { swap(a, i, j); i++; }
        swap(a, i, hi);
        return i;
    }

    // The k-th smallest value of a (0-based). May reorder a.
    static int select(int[] a, int k, Random rnd) {
        if (k < 0 || k >= a.length) throw new IllegalArgumentException("k = " + k + " is outside 0.." + (a.length - 1));
        int lo = 0, hi = a.length - 1;
        while (lo < hi) {
            swap(a, lo + rnd.nextInt(hi - lo + 1), hi);   // a random pivot: no input is bad every time
            int p = partition(a, lo, hi);
            if (k == p) return a[p];
            if (k < p) hi = p - 1;
            else lo = p + 1;
        }
        return a[lo];
    }

    // CHECKS
    public static void main(String[] args) {
        int[] small = {7, 2, 9, 4, 1};
        check("smallest, median and largest of a small array", List.of(1, 4, 9),
            () -> List.of(select(small.clone(), 0, new Random(1)), select(small.clone(), 2, new Random(1)), select(small.clone(), 4, new Random(1))));
        check("duplicates count as separate positions", 3, () -> select(new int[] {3, 5, 3, 3}, 2, new Random(1)));
        check("k out of range is rejected", "IllegalArgumentException", () -> {
            try { select(new int[] {1, 2}, 2, new Random(1)); return "no exception"; }
            catch (IllegalArgumentException e) { return "IllegalArgumentException"; }
        });
        check("matches sorting on 300 random arrays", "all 300 agree", () -> {
            Random rnd = new Random(5);
            for (int t = 0; t < 300; t++) {
                int[] a = new int[1 + rnd.nextInt(40)];
                for (int i = 0; i < a.length; i++) a[i] = rnd.nextInt(20) - 10;
                int k = rnd.nextInt(a.length);
                int[] sorted = a.clone();
                Arrays.sort(sorted);
                int got = select(a.clone(), k, rnd);
                if (got != sorted[k]) return "array " + t + " " + Arrays.toString(a) + " k=" + k + ": got " + got;
            }
            return "all 300 agree";
        });
        check("a sorted array of 200,000 is fast", "under 2 s", () -> {
            int[] a = new int[200_000];
            for (int i = 0; i < a.length; i++) a[i] = i;
            long start = System.nanoTime();
            int got = select(a, 100_000, new Random(5));
            long ms = (System.nanoTime() - start) / 1_000_000;
            return got != 100_000 ? "wrong answer " + got : ms < 2000 ? "under 2 s" : ms + " ms";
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
