import java.util.*;

public class Practice {
    static double mean(double[] xs) {
        throw new UnsupportedOperationException("TODO: sum divided by length");
    }

    static double variance(double[] xs) {
        throw new UnsupportedOperationException("TODO: squared deviations over n - 1");
    }

    static double[] diffCi(double[] a, double[] b) {
        throw new UnsupportedOperationException("TODO: difference of means ± 1.96 standard errors");
    }

    static String verdict(double[] a, double[] b) {
        throw new UnsupportedOperationException("TODO: compare the interval with 0");
    }

    // CHECKS
    static String f(double x) { return String.format(Locale.ROOT, "%.6f", x); }

    public static void main(String[] args) {
        double[] a = {10, 12, 14, 12}, b = {11, 11.5, 12.5, 13};
        check("mean and sample variance", "12.000000 2.666667", () -> f(mean(a)) + " " + f(variance(a)));
        check("the interval for the difference", f(-1.96 * Math.sqrt(8.0 / 3 / 4 + 2.5 / 3 / 4)) + " " + f(1.96 * Math.sqrt(8.0 / 3 / 4 + 2.5 / 3 / 4)),
            () -> { double[] ci = diffCi(a, b); return f(ci[0]) + " " + f(ci[1]); });
        check("a small noisy gap is not a verdict", "no clear difference", () -> verdict(a, b));
        check("a consistent gap is", "a slower a faster a slower", () -> {
            double[] slow = {14.8, 14.7, 14.9, 14.8, 14.7, 14.8}, fast = {7.8, 7.9, 7.8, 7.8, 7.9, 7.8}, close = {7.9, 8.0, 7.9, 7.9, 8.0, 7.9};
            return verdict(slow, fast) + " " + verdict(fast, slow) + " " + verdict(close, fast);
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
