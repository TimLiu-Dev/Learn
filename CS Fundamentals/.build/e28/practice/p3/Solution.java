import java.util.*;

public class Practice {
    // Log-linear histogram: exact below 2^bits, then 2^bits equal sub-buckets per power of two.
    static class LogLinear {
        final int bits, sub;
        final long[] counts;
        long total;

        LogLinear(int bits) { this.bits = bits; this.sub = 1 << bits; this.counts = new long[64 * sub]; }

        // The smallest value that lands in bucket i
        long lowerBound(int i) { return i < sub ? i : (long) ((i - sub) % sub + sub) << ((i - sub) / sub); }

        void record(long v) { counts[index(v)]++; total++; }

        int index(long v) {
            if (v < sub) return (int) v;
            int e = 63 - Long.numberOfLeadingZeros(v);           // position of the highest set bit
            int shift = e - bits;
            return sub + shift * sub + (int) ((v >> shift) - sub);
        }

        long percentile(double q) {
            long rank = (long) Math.ceil(q * total), seen = 0;
            for (int i = 0; i < counts.length; i++) {
                seen += counts[i];
                if (seen >= rank) return lowerBound(i);
            }
            throw new IllegalStateException("empty histogram");
        }
    }

    // CHECKS
    public static void main(String[] args) {
        check("small values get a bucket each", List.of(0, 1, 2, 3), () -> List.of(new LogLinear(2).index(0), new LogLinear(2).index(1), new LogLinear(2).index(2), new LogLinear(2).index(3)));
        check("4..7 are exact too", List.of(4, 5, 6, 7), () -> { LogLinear h = new LogLinear(2); return List.of(h.index(4), h.index(5), h.index(6), h.index(7)); });
        check("8 and 9 share a bucket of width 2", List.of(8, 8, 9, 9), () -> { LogLinear h = new LogLinear(2); return List.of(h.index(8), h.index(9), h.index(10), h.index(11)); });
        check("1000 lands in bucket 35, which starts at 896", "35 896", () -> { LogLinear h = new LogLinear(2); return h.index(1000) + " " + h.lowerBound(h.index(1000)); });
        check("a bucket is never wider than 1/32 of its values", true, () -> {
            LogLinear h = new LogLinear(5);
            for (long v : new long[] { 33, 1_000, 123_456, 9_876_543_210L }) {
                long lo = h.lowerBound(h.index(v));
                if (lo > v || (v - lo) * 32 >= lo + 32) return false;
            }
            return true;
        });
        check("percentiles come from the bucket holding the rank", "48 96 1", () -> {
            LogLinear h = new LogLinear(2);
            for (long v = 1; v <= 100; v++) h.record(v);
            return h.percentile(0.50) + " " + h.percentile(0.99) + " " + h.percentile(0.01);
        });
        check("a long tail shows up in p99 but not in p50", "20 true", () -> {
            LogLinear h = new LogLinear(4);
            for (int i = 0; i < 980; i++) h.record(20);
            for (int i = 0; i < 20; i++) h.record(5_000);
            return h.percentile(0.50) + " " + (h.percentile(0.99) > 4_500);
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
