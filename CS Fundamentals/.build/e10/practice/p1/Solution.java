import java.util.Locale;
import java.util.Objects;
import java.util.function.ToDoubleFunction;

public class Practice {
    // Centered finite differences: df/dx_i ≈ (f(x + h e_i) - f(x - h e_i)) / 2h
    static double[] numericGradient(ToDoubleFunction<double[]> f, double[] x, double h) {
        double[] g = new double[x.length];
        for (int i = 0; i < x.length; i++) {
            double saved = x[i];
            x[i] = saved + h;
            double up = f.applyAsDouble(x);
            x[i] = saved - h;
            double down = f.applyAsDouble(x);
            x[i] = saved;                    // put it back, or later coordinates see a moved point
            g[i] = (up - down) / (2 * h);
        }
        return g;
    }

    static double relativeError(double a, double b) {
        double scale = Math.max(Math.abs(a), Math.abs(b));
        return scale == 0 ? 0.0 : Math.abs(a - b) / scale;
    }

    // CHECKS
    static String f(double x) { return String.format(Locale.ROOT, "%.6f", x); }

    public static void main(String[] args) {
        ToDoubleFunction<double[]> fn = x -> x[0] * x[0] + 3 * x[0] * x[1];
        check("numeric gradient matches the calculus", "1.000000 6.000000", () -> {
            double[] g = numericGradient(fn, new double[] {2, -1}, 1e-5);
            return f(g[0]) + " " + f(g[1]);
        });
        check("the input point is left unchanged", "[2.0, -1.0, 0.5]", () -> {
            double[] x = {2, -1, 0.5};
            numericGradient(v -> (v[0] + v[1] + v[2]) * (v[0] + v[1] + v[2]), x, 1e-5);
            return java.util.Arrays.toString(x);
        });
        check("relative error handles zeros and scale", "0.000000 0.010000 1.000000",
            () -> f(relativeError(0, 0)) + " " + f(relativeError(100, 99)) + " " + f(relativeError(1e-3, 0)));
        check("the check catches a backprop that forgets tanh's derivative", "true true", () -> {
            ToDoubleFunction<double[]> loss = w -> { double e = Math.tanh(w[0] * 0.8) - 0.3; return e * e; };
            double h = Math.tanh(1.5 * 0.8);
            double correct = 2 * (h - 0.3) * (1 - h * h) * 0.8, buggy = 2 * (h - 0.3) * 0.8;
            double numeric = numericGradient(loss, new double[] {1.5}, 1e-5)[0];
            return (relativeError(correct, numeric) < 1e-7) + " " + (relativeError(buggy, numeric) > 1e-2);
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
