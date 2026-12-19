import java.util.Locale;
import java.util.Objects;

public class Practice {
    static void groverStep(double[] amp, int marked) {
        amp[marked] = -amp[marked];                         // the oracle: one query
        double sum = 0;
        for (double a : amp) sum += a;
        double mean = sum / amp.length;
        for (int i = 0; i < amp.length; i++) amp[i] = 2 * mean - amp[i];   // inversion about the mean
    }

    static int iterations(int n) {
        return (int) Math.floor(Math.PI / 4 * Math.sqrt(1 << n));
    }

    static double successAfter(int n, int marked, int k) {
        int size = 1 << n;
        double[] amp = new double[size];
        java.util.Arrays.fill(amp, 1 / Math.sqrt(size));
        for (int i = 0; i < k; i++) groverStep(amp, marked);
        return amp[marked] * amp[marked];                   // Born rule: probability = amplitude²
    }

    // CHECKS
    static String f(double x) { return String.format(Locale.ROOT, "%.4f", x); }

    public static void main(String[] args) {
        check("one step finds 1 item in 4 with certainty", "1.0000", () -> f(successAfter(2, 3, 1)));
        check("three steps for N = 16 give 0.9613", "0.9613", () -> f(successAfter(4, 11, 3)));
        check("too many steps overshoot", "0.0204", () -> f(successAfter(4, 11, 6)));
        check("a step keeps the total probability at 1", "1.0000", () -> {
            double[] amp = new double[8];
            java.util.Arrays.fill(amp, 1 / Math.sqrt(8.0));
            for (int i = 0; i < 5; i++) groverStep(amp, 2);
            double s = 0; for (double a : amp) s += a * a;
            return f(s);
        });
        check("the best number of steps grows like the square root of N", "3 25 804", () -> iterations(4) + " " + iterations(10) + " " + iterations(20));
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
