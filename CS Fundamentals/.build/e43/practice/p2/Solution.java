import java.util.*;

public class Practice {
    // Adam's state for n weights: running means of the gradient (m) and of its square (v)
    static final class Adam {
        final double lr, beta1 = 0.9, beta2 = 0.999, eps = 1e-8;
        final double[] m, v;
        int t = 0;

        Adam(int n, double lr) { this.lr = lr; m = new double[n]; v = new double[n]; }

        void step(double[] w, double[] g) {
            t++;
            for (int i = 0; i < w.length; i++) {
                m[i] = beta1 * m[i] + (1 - beta1) * g[i];
                v[i] = beta2 * v[i] + (1 - beta2) * g[i] * g[i];
                double mHat = m[i] / (1 - Math.pow(beta1, t));      // m and v start at 0, so early averages are too small
                double vHat = v[i] / (1 - Math.pow(beta2, t));
                w[i] -= lr * mHat / (Math.sqrt(vHat) + eps);
            }
        }
    }

    // CHECKS
    static String f(double x) { return String.format(Locale.ROOT, "%.6f", x); }

    public static void main(String[] args) {
        check("the first step is about lr for any gradient size", "-0.010000 0.010000 -0.010000", () -> {
            double[] w = {0, 0, 0};
            new Adam(3, 0.01).step(w, new double[] {0.001, -5.0, 1000.0});
            return f(w[0]) + " " + f(w[1]) + " " + f(w[2]);
        });
        check("a zero gradient leaves the weight alone", 2.5, () -> {
            double[] w = {2.5};
            new Adam(1, 0.001).step(w, new double[] {0.0});
            return w[0];
        });
        check("two steps match the algorithm by hand", "-0.100000 " + f(-0.1 + 0.1 * 0.01 / 0.19) + " 2", () -> {
            double[] w = {0};
            Adam adam = new Adam(1, 0.1);
            adam.step(w, new double[] {1.0});
            String first = f(w[0]);
            adam.step(w, new double[] {-1.0});
            return first + " " + f(w[0]) + " " + adam.t;
        });
        check("it walks down a parabola", true, () -> {
            double[] w = {0};
            Adam adam = new Adam(1, 0.05);
            for (int i = 0; i < 400; i++) adam.step(w, new double[] {2 * (w[0] - 3)});   // f(w) = (w - 3)²
            return Math.abs(w[0] - 3) < 0.05;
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
