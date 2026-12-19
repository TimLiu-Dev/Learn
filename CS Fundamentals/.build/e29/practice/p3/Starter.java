import java.util.Arrays;
import java.util.Locale;
import java.util.Objects;
import java.util.Random;
import java.util.function.ToDoubleFunction;

public class Practice {
    static double sigmoid(double z) { return 1 / (1 + Math.exp(-z)); }
    static double dot(double[] a, double[] b) { double s = 0; for (int i = 0; i < a.length; i++) s += a[i] * b[i]; return s; }

    // Central differences, one coordinate at a time. Must not change p.
    static double[] numericGradient(ToDoubleFunction<double[]> f, double[] p, double h) {
        throw new UnsupportedOperationException("TODO: (f(p + h e_i) - f(p - h e_i)) / (2h) for each i");
    }

    // Loss = (sigmoid(w·x + b) - y)^2. Returns [dL/dw_0, ..., dL/dw_(n-1), dL/db].
    static double[] neuronGrad(double[] w, double b, double[] x, double y) {
        throw new UnsupportedOperationException("TODO: forward: z, a. backward: dL/da * da/dz * dz/dw");
    }

    // CHECKS
    static String f(double[] v) {
        StringBuilder sb = new StringBuilder();
        for (double d : v) sb.append(sb.length() > 0 ? " " : "").append(String.format(Locale.ROOT, "%.4f", d + 0.0));
        return sb.toString();
    }

    public static void main(String[] args) {
        check("numeric gradient of x squared y plus 3y at (2, 1) is (4, 7)", "4.0000 7.0000",
            () -> f(numericGradient(p -> p[0] * p[0] * p[1] + 3 * p[1], new double[] {2, 1}, 1e-6)));
        check("numeric gradient leaves its input alone", "[2.0, 1.0]", () -> {
            double[] p = {2, 1};
            numericGradient(q -> q[0] * q[1], p, 1e-6);
            return Arrays.toString(p); });
        check("the bias gradient is dL by dz", "-0.5000 -0.5000 -0.2500", () -> f(neuronGrad(new double[] {1, -1}, 0, new double[] {2, 2}, 1)));
        check("chain rule matches the numeric gradient on random neurons", true, () -> {
            Random rnd = new Random(7);
            for (int trial = 0; trial < 20; trial++) {
                int n = 1 + rnd.nextInt(4);
                double[] w = new double[n], x = new double[n];
                for (int i = 0; i < n; i++) w[i] = rnd.nextGaussian();
                for (int i = 0; i < n; i++) x[i] = rnd.nextGaussian();
                double b = rnd.nextGaussian(), y = rnd.nextBoolean() ? 1 : 0;
                double[] wb = Arrays.copyOf(w, n + 1);
                wb[n] = b;
                double[] numeric = numericGradient(p -> { double a = sigmoid(dot(Arrays.copyOf(p, n), x) + p[n]); return (a - y) * (a - y); }, wb, 1e-6);
                double[] mine = neuronGrad(w, b, x, y);
                for (int i = 0; i <= n; i++) if (Math.abs(numeric[i] - mine[i]) > 1e-6) return false;
            }
            return true; });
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
