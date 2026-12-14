import java.util.*;

// Why averages lie, and two ways to get percentiles from buckets instead of keeping every value.
public class Percentiles {
    // Log-linear ("HDR-style") buckets: exact below 2^bits, then 2^bits sub-buckets per power of two.
    static class LogLinear {
        final int bits, sub;
        final long[] counts = new long[64 * 256];
        long total;
        LogLinear(int bits) { this.bits = bits; this.sub = 1 << bits; }

        int index(long v) {
            if (v < sub) return (int) v;                       // small values get their own bucket
            int shift = (63 - Long.numberOfLeadingZeros(v)) - bits;
            return sub + shift * sub + (int) ((v >> shift) - sub);
        }
        long lower(int i) {
            if (i < sub) return i;
            int shift = (i - sub) / sub, top = (i - sub) % sub + sub;
            return (long) top << shift;
        }
        long upper(int i) { return i < sub ? i : lower(i) + (1L << ((i - sub) / sub)) - 1; }

        void record(long v) { counts[index(v)]++; total++; }
        int used() { int n = 0; for (long c : counts) if (c > 0) n++; return n; }

        long quantile(double q) {
            long rank = (long) Math.ceil(q * total), seen = 0;
            for (int i = 0; i < counts.length; i++) {
                seen += counts[i];
                if (seen >= rank) return (lower(i) + upper(i)) / 2;   // the bucket's middle
            }
            throw new IllegalStateException();
        }
    }

    // Prometheus-style fixed buckets with linear interpolation inside the bucket (like histogram_quantile)
    static double fixedQuantile(long[] sortedMicros, double[] boundsMs, double q) {
        long[] cum = new long[boundsMs.length];
        int j = 0;
        for (int b = 0; b < boundsMs.length; b++) {
            while (j < sortedMicros.length && sortedMicros[j] <= boundsMs[b] * 1000) j++;
            cum[b] = j;
        }
        double rank = q * sortedMicros.length;
        for (int b = 0; b < boundsMs.length; b++) {
            if (cum[b] >= rank) {
                double lo = b == 0 ? 0 : boundsMs[b - 1], below = b == 0 ? 0 : cum[b - 1];
                return lo + (boundsMs[b] - lo) * (rank - below) / (cum[b] - below);
            }
        }
        return boundsMs[boundsMs.length - 1];
    }

    static long exact(long[] sorted, double q) { return sorted[(int) Math.ceil(q * sorted.length) - 1]; }

    public static void main(String[] args) {
        Random r = new Random(42);
        int n = 1_000_000;
        long[] micros = new long[n];
        for (int i = 0; i < n; i++) {
            boolean slow = r.nextDouble() < 0.03;                // 3% take the slow path (cache miss, retry, GC)
            double ms = slow ? Math.exp(Math.log(600) + 0.25 * r.nextGaussian()) : Math.exp(Math.log(20) + 0.35 * r.nextGaussian());
            micros[i] = Math.max(1, Math.round(ms * 1000));
        }
        long[] sorted = micros.clone();
        Arrays.sort(sorted);
        double mean = Arrays.stream(micros).average().orElseThrow() / 1000;
        long near = Arrays.stream(micros).filter(v -> Math.abs(v / 1000.0 - mean) <= mean * 0.1).count();
        System.out.println("== 1,000,000 request latencies, exact (all values kept and sorted)");
        System.out.printf("mean %.1f ms   p50 %.1f   p90 %.1f   p99 %.1f   p99.9 %.1f   max %.1f%n", mean,
                exact(sorted, 0.5) / 1000.0, exact(sorted, 0.9) / 1000.0, exact(sorted, 0.99) / 1000.0,
                exact(sorted, 0.999) / 1000.0, sorted[n - 1] / 1000.0);
        System.out.printf("requests within 10%% of the mean: %.2f%%%n", 100.0 * near / n);

        System.out.println();
        System.out.println("== Fixed buckets (Prometheus defaults, in ms), linear interpolation");
        double[] bounds = { 5, 10, 25, 50, 100, 250, 500, 1000, 2500, 5000, 10000 };
        for (double q : new double[] { 0.5, 0.99 }) {
            double est = fixedQuantile(sorted, bounds, q), truth = exact(sorted, q) / 1000.0;
            System.out.printf("p%-4s estimate %7.1f ms   true %7.1f ms   error %+6.1f%%%n", fmt(q), est, truth, 100 * (est - truth) / truth);
        }

        System.out.println();
        System.out.println("== Log-linear buckets, values in microseconds");
        for (int bits : new int[] { 3, 5, 7 }) {
            LogLinear h = new LogLinear(bits);
            for (long v : micros) h.record(v);
            StringBuilder line = new StringBuilder("%3d sub-buckets, %4d in use:".formatted(1 << bits, h.used()));
            for (double q : new double[] { 0.5, 0.99, 0.999 }) {
                double est = h.quantile(q) / 1000.0, truth = exact(sorted, q) / 1000.0;
                line.append("  p%s %.1f (%+.2f%%)".formatted(fmt(q), est, 100 * (est - truth) / truth));
            }
            System.out.println(line);
        }
    }

    static String fmt(double q) { return q == 0.5 ? "50" : q == 0.99 ? "99" : "99.9"; }
}
