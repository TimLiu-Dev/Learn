import java.nio.charset.StandardCharsets;
import java.util.*;

// Count-min sketch: d rows of w counters. add bumps one counter per row; estimate takes the smallest.
public class CountMin {
    final int w, d;
    private final int[][] table;

    CountMin(double epsilon, double delta) {
        w = (int) Math.ceil(Math.E / epsilon);                  // width: error at most epsilon * n...
        d = (int) Math.ceil(Math.log(1 / delta));               // depth: ...except with probability delta
        table = new int[d][w];
    }

    private int column(int row, long h) {                       // h1 + row * h2, as L56's Bloom filter
        int h1 = (int) h, h2 = (int) (h >>> 32);
        return Math.floorMod(h1 + row * h2, w);
    }

    void add(String key) { long h = hash64(key); for (int r = 0; r < d; r++) table[r][column(r, h)]++; }

    int estimate(String key) {
        long h = hash64(key);
        int min = Integer.MAX_VALUE;
        for (int r = 0; r < d; r++) min = Math.min(min, table[r][column(r, h)]);
        return min;
    }

    static long hash64(String s) {                              // FNV-1a, then MurmurHash3's fmix64 (L56)
        long h = 0xcbf29ce484222325L;
        for (byte b : s.getBytes(StandardCharsets.UTF_8)) { h ^= b & 0xff; h *= 0x100000001b3L; }
        h ^= h >>> 33; h *= 0xff51afd7ed558ccdL;
        h ^= h >>> 33; h *= 0xc4ceb9fe1a85ec53L;
        return h ^ (h >>> 33);
    }

    // A Zipf-like stream: page r (1-based) is viewed with probability proportional to 1/r.
    static List<String> zipfStream(int n, int pages, Random rnd) {
        double[] cdf = new double[pages];
        double sum = 0;
        for (int r = 1; r <= pages; r++) { sum += 1.0 / r; cdf[r - 1] = sum; }
        List<String> out = new ArrayList<>(n);
        for (int t = 0; t < n; t++) {
            int i = Arrays.binarySearch(cdf, rnd.nextDouble() * sum);
            out.add("/page/" + ((i >= 0 ? i : -i - 1) + 1));
        }
        return out;
    }

    public static void main(String[] args) {
        int n = 1_000_000;
        List<String> stream = zipfStream(n, 50_000, new Random(5));
        CountMin cm = new CountMin(0.001, 0.01);
        Map<String, Integer> exact = new HashMap<>();
        for (String page : stream) { cm.add(page); exact.merge(page, 1, Integer::sum); }

        System.out.println("sketch: " + cm.d + " rows x " + cm.w + " counters = " + cm.d * cm.w * 4 / 1024 + " KB; exact map: " + exact.size() + " keys");
        exact.entrySet().stream().sorted(Map.Entry.<String, Integer>comparingByValue().reversed()).limit(5)
            .forEach(e -> System.out.println(String.format("%-12s exact %6d  estimate %6d", e.getKey(), e.getValue(), cm.estimate(e.getKey()))));
        List<Integer> over = new ArrayList<>();
        for (var e : exact.entrySet()) over.add(cm.estimate(e.getKey()) - e.getValue());
        double bound = 0.001 * n;
        System.out.println("never under: " + over.stream().allMatch(x -> x >= 0) + ", largest over: " + Collections.max(over) + ", bound epsilon*n = " + (int) bound);
        System.out.println("keys over the bound: " + over.stream().filter(x -> x > bound).count() + " of " + over.size() + " (delta allows 1%)");
    }
}
