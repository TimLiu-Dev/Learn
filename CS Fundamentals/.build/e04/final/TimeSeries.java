// Requests per minute: late events add to a minute, and the dashboard asks for the total and
// the peak minute over any range. A Fenwick tree answers totals, a max segment tree answers peaks.
import java.util.*;

public class TimeSeries {
    interface Metrics {
        void record(int minute, long count);                 // add count to that minute
        long total(int from, int to);                        // sum over [from, to)
        long peak(int from, int to);                         // max over [from, to), 0 if empty
    }

    static final class TreeMetrics implements Metrics {
        private final int n;
        private final long[] fen, value, seg;                // Fenwick, counts per minute, max segment tree
        TreeMetrics(int n) { this.n = n; fen = new long[n + 1]; value = new long[n]; seg = new long[2 * n]; }
        public void record(int minute, long count) {
            for (int i = minute + 1; i <= n; i += i & -i) fen[i] += count;
            value[minute] += count;
            int j = minute + n;
            seg[j] = value[minute];
            while (j > 1) { j /= 2; seg[j] = Math.max(seg[2 * j], seg[2 * j + 1]); }
        }
        private long prefix(int count) { long s = 0; for (int i = count; i > 0; i -= i & -i) s += fen[i]; return s; }
        public long total(int from, int to) { return prefix(to) - prefix(from); }
        public long peak(int from, int to) {
            long res = 0;
            for (int l = from + n, r = to + n; l < r; l /= 2, r /= 2) {
                if ((l & 1) == 1) res = Math.max(res, seg[l++]);
                if ((r & 1) == 1) res = Math.max(res, seg[--r]);
            }
            return res;
        }
    }

    static final class BruteMetrics implements Metrics {
        private final long[] value;
        BruteMetrics(int n) { value = new long[n]; }
        public void record(int minute, long count) { value[minute] += count; }
        public long total(int from, int to) { long s = 0; for (int i = from; i < to; i++) s += value[i]; return s; }
        public long peak(int from, int to) { long m = 0; for (int i = from; i < to; i++) m = Math.max(m, value[i]); return m; }
    }

    // One random operation; returns a checksum so the JIT can't skip the work.
    static long step(Metrics m, int n, Random rnd) {
        switch (rnd.nextInt(3)) {
            case 0: m.record(rnd.nextInt(n), rnd.nextLong(1, 100)); return 0;
            case 1: { int a = rnd.nextInt(n + 1); return m.total(a, rnd.nextInt(a, n + 1)); }
            default: { int a = rnd.nextInt(n + 1); return m.peak(a, rnd.nextInt(a, n + 1)); }
        }
    }

    static double nsPerOp(Metrics m, int n, int ops) {
        Random rnd = new Random(1);
        long sink = 0, t0 = System.nanoTime();
        for (int i = 0; i < ops; i++) sink += step(m, n, rnd);
        double ns = (double) (System.nanoTime() - t0) / ops;
        if (sink < 0) throw new AssertionError();
        return ns;
    }

    public static void main(String[] args) {
        Random rnd = new Random(2026);
        int checked = 0;
        for (int t = 0; t < 2000; t++) {
            int n = rnd.nextInt(1, 60);
            Metrics tree = new TreeMetrics(n), brute = new BruteMetrics(n);
            for (int k = 0; k < 100; k++) {
                long seed = rnd.nextLong();
                if (step(tree, n, new Random(seed)) != step(brute, n, new Random(seed))) throw new AssertionError("n=" + n);
                checked++;
            }
        }
        System.out.println("differential test: " + checked + " random operations, trees agree with brute force");

        for (int w = 0; w < 3; w++) { nsPerOp(new TreeMetrics(1 << 12), 1 << 12, 200_000); nsPerOp(new BruteMetrics(1 << 12), 1 << 12, 2_000); }   // warm-up
        System.out.println("\n        n   tree ns/op   brute ns/op   log2 n");
        for (int k : new int[]{10, 14, 18, 20}) {
            int n = 1 << k;
            double tree = nsPerOp(new TreeMetrics(n), n, 1_000_000);
            double brute = nsPerOp(new BruteMetrics(n), n, k <= 14 ? 100_000 : 3_000);
            System.out.printf("%9d %12.0f %13.0f %8d%n", n, tree, brute, k);
        }
    }
}
