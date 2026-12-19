import java.util.Locale;
import java.util.Objects;
import java.util.function.DoubleUnaryOperator;

public class Practice {
    record Root(double x, int steps) {}

    static Root newton(DoubleUnaryOperator f, DoubleUnaryOperator df, double x0) {
        double x = x0;
        for (int step = 1; step <= 50; step++) {
            double slope = df.applyAsDouble(x);
            if (slope == 0.0) throw new ArithmeticException("flat tangent at x = " + x);
            double dx = f.applyAsDouble(x) / slope;
            x -= dx;
            if (Math.abs(dx) < 1e-12) return new Root(x, step);
        }
        throw new IllegalStateException("no convergence after 50 steps, last x = " + x);
    }

    // CHECKS
    public static void main(String[] args) {
        check("finds the square root of 2 in a handful of steps", true, () -> {
            Root r = newton(x -> x * x - 2, x -> 2 * x, 1.0);
            return Math.abs(r.x() - Math.sqrt(2)) < 1e-15 && r.steps() <= 7; });
        check("finds the cube root of 10", "10.000000000", () -> {
            Root r = newton(x -> x * x * x - 10, x -> 3 * x * x, 2.0);
            return String.format(Locale.ROOT, "%.9f", r.x() * r.x() * r.x()); });
        check("a flat tangent throws ArithmeticException", "ArithmeticException", () -> {
            try { newton(x -> x * x - 2, x -> 2 * x, 0.0); return "no exception"; }
            catch (ArithmeticException e) { return "ArithmeticException"; } });
        check("a start that cycles throws IllegalStateException", "IllegalStateException", () -> {
            try { newton(x -> x * x * x - 2 * x + 2, x -> 3 * x * x - 2, 0.0); return "no exception"; }
            catch (IllegalStateException e) { return "IllegalStateException"; } });
        check("the same start from the other side also converges", true, () -> {
            Root r = newton(x -> x * x * x - 2 * x + 2, x -> 3 * x * x - 2, -2.0);
            return Math.abs(r.x() * r.x() * r.x() - 2 * r.x() + 2) < 1e-12; });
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
