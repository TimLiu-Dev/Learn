import java.util.Locale;
import java.util.Objects;
import java.util.function.DoubleUnaryOperator;

public class Practice {
    static double trapezoid(DoubleUnaryOperator f, double a, double b, int n) {
        double h = (b - a) / n;
        double sum = (f.applyAsDouble(a) + f.applyAsDouble(b)) / 2;          // the two ends count half
        for (int i = 1; i < n; i++) sum += f.applyAsDouble(a + i * h);
        return sum * h;
    }

    static double simpson(DoubleUnaryOperator f, double a, double b, int n) {
        if (n <= 0 || n % 2 != 0) throw new IllegalArgumentException("Simpson needs an even number of strips, got " + n);
        double h = (b - a) / n;
        double sum = f.applyAsDouble(a) + f.applyAsDouble(b);
        for (int i = 1; i < n; i++) sum += (i % 2 == 1 ? 4 : 2) * f.applyAsDouble(a + i * h);   // odd points 4, even points 2
        return sum * h / 3;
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
