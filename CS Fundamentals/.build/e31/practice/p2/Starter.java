import java.util.Locale;
import java.util.Objects;
import java.util.function.DoubleUnaryOperator;

public class Practice {
    static double trapezoid(DoubleUnaryOperator f, double a, double b, int n) {
        throw new UnsupportedOperationException("TODO: h * (f(a)/2 + f(a+h) + ... + f(b)/2)");
    }

    static double simpson(DoubleUnaryOperator f, double a, double b, int n) {
        throw new UnsupportedOperationException("TODO: h/3 * (f(a) + 4f(a+h) + 2f(a+2h) + ... + f(b)); n must be even");
    }

    // CHECKS
    static String f(double x) { return String.format(Locale.ROOT, "%.6f", x); }

    public static void main(String[] args) {
        check("trapezoid is exact on a straight line", "8.000000", () -> f(trapezoid(x -> 3 * x + 1, 0, 2, 1)));
        check("simpson is exact on a cubic with 2 strips", "64.000000", () -> f(simpson(x -> x * x * x, 0, 4, 2)));
        check("simpson rejects an odd number of strips", "IllegalArgumentException", () -> {
            try { simpson(Math::sin, 0, Math.PI, 7); return "no exception"; }
            catch (IllegalArgumentException e) { return "IllegalArgumentException"; } });
        check("simpson gets the area under sin close with 10 strips", true, () -> Math.abs(simpson(Math::sin, 0, Math.PI, 10) - 2) < 2e-4);
        check("doubling n makes the trapezoid error about 4 times smaller", "4.0", () ->
            String.format(Locale.ROOT, "%.1f", Math.abs(trapezoid(Math::sin, 0, Math.PI, 10) - 2) / Math.abs(trapezoid(Math::sin, 0, Math.PI, 20) - 2)));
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
