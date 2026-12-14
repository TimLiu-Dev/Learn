import java.util.*;
import java.util.function.Function;

// Shared helpers for E12: unit vectors, a seeded dataset, exact top-k with a heap, recall, timing.
public class Vec {
    static float dot(float[] a, float[] b) {
        float s = 0f;
        for (int i = 0; i < a.length; i++) s += a[i] * b[i];
        return s;
    }

    static float[] normalize(float[] v) {
        float n = (float) Math.sqrt(dot(v, v));
        float[] out = new float[v.length];
        for (int i = 0; i < v.length; i++) out[i] = v[i] / n;
        return out;
    }

    // n unit vectors around `clusters` random centres: seeded, so every run (and both languages) see the same data.
    static float[][] dataset(int n, int dims, int clusters, long seed) {
        Random rnd = new Random(seed);
        float[][] centres = new float[clusters][dims];
        for (float[] c : centres) for (int j = 0; j < dims; j++) c[j] = (float) rnd.nextGaussian();
        float[][] out = new float[n][];
        for (int i = 0; i < n; i++) {
            float[] c = centres[rnd.nextInt(clusters)];
            float[] v = new float[dims];
            for (int j = 0; j < dims; j++) v[j] = c[j] + 0.6f * (float) rnd.nextGaussian();
            out[i] = normalize(v);
        }
        return out;
    }

    record Hit(int id, float score) {}

    static final Comparator<Hit> WORST_FIRST =
        Comparator.comparingDouble((Hit h) -> h.score()).thenComparing(Hit::id, Comparator.reverseOrder());   // ties: the lower id wins

    // The k candidates with the highest dot product with q, best first. Cost: O(m·d + m log k) for m candidates.
    static int[] topK(float[][] data, float[] q, int k, int[] candidates) {
        PriorityQueue<Hit> heap = new PriorityQueue<>(k + 1, WORST_FIRST);   // min-heap: the worst of the best k on top
        for (int id : candidates) {
            Hit hit = new Hit(id, dot(data[id], q));
            if (heap.size() < k) heap.add(hit);
            else if (WORST_FIRST.compare(hit, heap.peek()) > 0) { heap.poll(); heap.add(hit); }
        }
        return heap.stream().sorted(WORST_FIRST.reversed()).mapToInt(Hit::id).toArray();
    }

    static double recall(int[] found, int[] truth) {
        Set<Integer> t = new HashSet<>();
        for (int id : truth) t.add(id);
        int hits = 0;
        for (int id : found) if (t.contains(id)) hits++;
        return (double) hits / truth.length;
    }

    static String fmt(String pattern, Object... args) { return String.format(Locale.ROOT, pattern, args); }

    record Timed(double msPerQuery, List<int[]> results) {}

    // Average milliseconds per query, after one untimed warm-up pass so the JIT has compiled the hot loop (L16, L24).
    static Timed msPerQuery(List<float[]> queries, Function<float[], int[]> search) {
        for (float[] q : queries) search.apply(q);
        long start = System.nanoTime();
        List<int[]> results = new ArrayList<>();
        for (float[] q : queries) results.add(search.apply(q));
        return new Timed((System.nanoTime() - start) / 1e6 / queries.size(), results);
    }
}
