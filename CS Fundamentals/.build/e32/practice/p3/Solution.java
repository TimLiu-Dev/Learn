import java.util.Arrays;
import java.util.Objects;

public class Practice {
    // Nearest rank: the value at 1-based rank ceil(q * n) of the sorted data.
    static double percentile(double[] xs, double q) {
        if (xs.length == 0 || q < 0 || q > 1) throw new IllegalArgumentException("need data and 0 <= q <= 1");
        double[] sorted = xs.clone();                       // a copy: the caller's array keeps its order
        Arrays.sort(sorted);
        int rank = Math.max(1, (int) Math.ceil(q * sorted.length));
        return sorted[rank - 1];
    }

    static boolean meetsSlo(double[] xs, double q, double limitMs) {
        return percentile(xs, q) <= limitMs;
    }

    // CHECKS
    public static void main(String[] args) {
        double[] h = new double[100];
        for (int i = 0; i < 100; i++) h[i] = i + 1;
        check("percentiles of 1 to 100", "50.0 99.0 100.0 1.0", () -> percentile(h, 0.5) + " " + percentile(h, 0.99) + " " + percentile(h, 1.0) + " " + percentile(h, 0.0));
        check("one slow request moves the max, not the median", "12.0 13.0 1000.0", () -> {
            double[] ms = {10, 11, 12, 13, 1000};
            return percentile(ms, 0.5) + " " + percentile(ms, 0.8) + " " + percentile(ms, 0.81); });
        check("the caller's array is not reordered", "[30.0, 10.0, 20.0]", () -> {
            double[] ms = {30, 10, 20};
            percentile(ms, 0.5);
            return Arrays.toString(ms); });
        check("an SLO on p99", "true false", () -> {
            double[] ms = new double[1000];
            for (int i = 0; i < 1000; i++) ms[i] = i < 985 ? 50 : 900;
            return meetsSlo(ms, 0.90, 300) + " " + meetsSlo(ms, 0.99, 300); });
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

