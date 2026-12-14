import java.util.*;

// Estimate the median of a long stream from a reservoir sample, then check against the exact answer.
public class StreamMedian {
    static void swap(int[] a, int i, int j) { int t = a[i]; a[i] = a[j]; a[j] = t; }

    static int select(int[] a, int k, Random rnd) {          // quickselect with random pivots
        int lo = 0, hi = a.length - 1;
        while (lo < hi) {
            swap(a, lo + rnd.nextInt(hi - lo + 1), hi);
            int pivot = a[hi], i = lo;
            for (int j = lo; j < hi; j++) if (a[j] < pivot) { swap(a, i, j); i++; }
            swap(a, i, hi);
            if (k == i) return a[i];
            if (k < i) hi = i - 1; else lo = i + 1;
        }
        return a[lo];
    }

    public static void main(String[] args) {
        Random rnd = new Random(5);
        int n = 1_000_000, k = 1_001;
        // A skewed stream: response times in ms, mostly small with a long tail.
        int[] stream = new int[n];
        for (int i = 0; i < n; i++) stream[i] = (int) (-200.0 * Math.log(1 - rnd.nextDouble()));
        int[] sample = new int[k];
        for (int i = 0; i < n; i++) {                         // Algorithm R, one pass
            if (i < k) sample[i] = stream[i];
            else { int j = rnd.nextInt(i + 1); if (j < k) sample[j] = stream[i]; }
        }
        int estimate = select(sample, k / 2, rnd);
        int exact = select(stream.clone(), n / 2, rnd);
        long below = Arrays.stream(stream).filter(x -> x < estimate).count();
        System.out.println("sample median " + estimate + " ms, exact median " + exact + " ms");
        System.out.println(String.format("the estimate sits at the %.1f%% point of the full stream", 100.0 * below / n));
    }
}
