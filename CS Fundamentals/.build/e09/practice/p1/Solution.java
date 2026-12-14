import java.util.Locale;
import java.util.Objects;

public class Practice {
    // One gradient-descent step for y = w*x + b on mean squared error. Returns {w, b}.
    // d(MSE)/dw = (2/n) * sum(err * x),  d(MSE)/db = (2/n) * sum(err),  err = w*x + b - y
    static double[] step(double[] xs, double[] ys, double w, double b, double lr) {
        double dw = 0, db = 0;
        for (int i = 0; i < xs.length; i++) {
            double err = w * xs[i] + b - ys[i];
            dw += 2 * err * xs[i] / xs.length;
            db += 2 * err / xs.length;
        }
        // Both updates use the derivatives computed from the old (w, b).
        return new double[] {w - lr * dw, b - lr * db};
    }

    static double[] fit(double[] xs, double[] ys, double lr, int steps) {
        double[] wb = {0, 0};
        for (int s = 0; s < steps; s++) wb = step(xs, ys, wb[0], wb[1], lr);
        return wb;
    }

    // CHECKS
    static String f(double x) { return String.format(Locale.ROOT, "%.4f", x); }

    public static void main(String[] args) {
        double[] xs = {1, 2, 3}, ys = {2, 4, 6};
        check("one step from zero matches the hand calculation", "1.8667 0.8000", () -> { double[] r = step(xs, ys, 0, 0, 0.1); return f(r[0]) + " " + f(r[1]); });
        check("a step at the minimum does not move", "2.0000 0.0000", () -> { double[] r = step(xs, ys, 2, 0, 0.1); return f(r[0]) + " " + f(r[1]); });
        check("fit finds the line y = 2x", "2.0000 0.0000", () -> { double[] r = fit(xs, ys, 0.05, 2000); return f(r[0]) + " " + f(Math.abs(r[1])); });
        check("a learning rate that is too big blows up", true, () -> { double w = fit(xs, ys, 0.5, 50)[0]; return Math.abs(w) > 1e6 || Double.isNaN(w); });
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
