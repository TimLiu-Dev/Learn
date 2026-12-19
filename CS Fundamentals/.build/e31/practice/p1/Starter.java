import java.util.Locale;
import java.util.Objects;
import java.util.function.DoubleUnaryOperator;

public class Practice {
    static double central(DoubleUnaryOperator f, double x, double h) {
        throw new UnsupportedOperationException("TODO: (f(x + h) - f(x - h)) / (2 * h)");
    }

    // The h in 1e-1, 1e-2, ..., 1e-12 whose central slope is closest to df(x).
    static double bestStep(DoubleUnaryOperator f, DoubleUnaryOperator df, double x) {
        throw new UnsupportedOperationException("TODO: try each Math.pow(10, -k) and keep the one with the smallest error");
    }

    // CHECKS
    static String f(double x) { return String.format(Locale.ROOT, "%.6f", x); }

    public static void main(String[] args) {
        check("the slope of x squared at 3 is 6", "6.000000", () -> f(central(x -> x * x, 3.0, 1e-3)));
        check("on a cubic the central difference is off by exactly h squared", "12.010000", () -> f(central(x -> x * x * x, 2.0, 0.1)));
        check("central beats forward at the same h", true, () -> Math.abs(central(Math::sin, 1.0, 1e-3) - Math.cos(1.0)) < 1e-6);
        check("the best step for sin at 1 is 1e-5, not the smallest", "1e-05", () -> String.format(Locale.ROOT, "%.0e", bestStep(Math::sin, Math::cos, 1.0)));
        check("the best step for exp at 0 is between 1e-7 and 1e-3", true, () -> { double h = bestStep(Math::exp, Math::exp, 0.0); return h > 1e-7 && h < 1e-3; });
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
