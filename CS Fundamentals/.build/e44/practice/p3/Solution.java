import java.util.*;

public class Practice {
    static double cov(double[] xs) {
        double m = 0, s = 0;
        for (double x : xs) m += x;
        m /= xs.length;
        for (double x : xs) s += (x - m) * (x - m);
        return Math.sqrt(s / (xs.length - 1)) / m;
    }

    static int steadyStart(double[] times, int k, double threshold) {
        for (int start = 0; start <= times.length - k; start++)
            if (cov(Arrays.copyOfRange(times, start, start + k)) < threshold) return start;
        return -1;
    }

    // CHECKS
    public static void main(String[] args) {
        check("cov of a window", String.format(Locale.ROOT, "%.6f %.6f", 0.0, 2.0 / 12),
            () -> String.format(Locale.ROOT, "%.6f %.6f", cov(new double[] {5, 5, 5}), cov(new double[] {10, 12, 14})));
        check("steady state starts after the warm-up", 3, () -> steadyStart(new double[] {31, 18, 12.5, 10.1, 10, 10.05, 10, 9.98}, 3, 0.02));
        check("a window that is steady from the start", 0, () -> steadyStart(new double[] {7.8, 7.9, 7.8, 7.9}, 4, 0.02));
        check("noise that never settles gives -1", "-1 -1",
            () -> steadyStart(new double[] {10, 14, 9, 13, 10, 15}, 3, 0.02) + " " + steadyStart(new double[] {10, 10}, 3, 0.02));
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
