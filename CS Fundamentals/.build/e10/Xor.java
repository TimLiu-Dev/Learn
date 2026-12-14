import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.Set;

public class Xor {
    // A 2-H-1 network: h = tanh(W1 x + b1), p = sigmoid(w2 . h + b2).
    // All parameters live in one flat array:
    // W1[j][k] = t[2j + k], b1[j] = t[2H + j], w2[j] = t[3H + j], b2 = t[4H]
    static final int H = 4;

    static String f(double x) { return String.format(Locale.ROOT, "%.4f", x); }

    static double predict(double[] t, double[] x) {
        double z = t[4 * H];
        for (int j = 0; j < H; j++) z += t[3 * H + j] * Math.tanh(t[2 * j] * x[0] + t[2 * j + 1] * x[1] + t[2 * H + j]);
        return 1 / (1 + Math.exp(-z));
    }

    static double loss(double[] t, List<double[]> xs, int[] ys) {
        double sum = 0;
        for (int i = 0; i < xs.size(); i++) { double p = predict(t, xs.get(i)); sum += ys[i] == 1 ? -Math.log(p) : -Math.log(1 - p); }
        return sum / xs.size();
    }

    // Backpropagation: run forward, keep h, then walk backwards multiplying local derivatives.
    static double[] gradient(double[] t, List<double[]> xs, int[] ys, boolean forgetTanh) {
        double[] g = new double[t.length];
        for (int i = 0; i < xs.size(); i++) {
            double[] x = xs.get(i);
            double[] h = new double[H];
            for (int j = 0; j < H; j++) h[j] = Math.tanh(t[2 * j] * x[0] + t[2 * j + 1] * x[1] + t[2 * H + j]);
            double z = t[4 * H];
            for (int j = 0; j < H; j++) z += t[3 * H + j] * h[j];
            double p = 1 / (1 + Math.exp(-z));
            double dz = (p - ys[i]) / xs.size();            // log loss + sigmoid, as in E09
            g[4 * H] += dz;                                  // d/d b2
            for (int j = 0; j < H; j++) {
                g[3 * H + j] += dz * h[j];                   // d/d w2[j]
                double dh = dz * t[3 * H + j];               // flows back into h[j]
                double da = forgetTanh ? dh : dh * (1 - h[j] * h[j]);   // tanh'(a) = 1 - tanh(a)^2
                g[2 * j] += da * x[0];                       // d/d W1[j][0]
                g[2 * j + 1] += da * x[1];                   // d/d W1[j][1]
                g[2 * H + j] += da;                          // d/d b1[j]
            }
        }
        return g;
    }

    // Centered finite differences: (L(t + h) - L(t - h)) / 2h for every parameter.
    static double maxRelativeError(double[] t, List<double[]> xs, int[] ys, double[] analytic) {
        double worst = 0;
        for (int i = 0; i < t.length; i++) {
            double saved = t[i];
            t[i] = saved + 1e-5; double up = loss(t, xs, ys);
            t[i] = saved - 1e-5; double down = loss(t, xs, ys);
            t[i] = saved;
            double numeric = (up - down) / 2e-5;
            worst = Math.max(worst, Math.abs(analytic[i] - numeric) / Math.max(1e-12, Math.max(Math.abs(analytic[i]), Math.abs(numeric))));
        }
        return worst;
    }

    public static void main(String[] args) {
        List<double[]> xs = List.of(new double[] {0, 0}, new double[] {0, 1}, new double[] {1, 0}, new double[] {1, 1});
        int[] ys = {0, 1, 1, 0};                              // XOR
        Random rnd = new Random(10);
        double[] t = new double[4 * H + 1];
        for (int i = 0; i < t.length; i++) t[i] = (i < 2 * H || (i >= 3 * H && i < 4 * H)) ? 2 * rnd.nextDouble() - 1 : 0.0;

        // First, a straight line (E09's logistic regression) on the same four points.
        double w1 = 0, w2 = 0, b = 0;
        for (int s = 0; s < 3000; s++) {
            double g1 = 0, g2 = 0, gb = 0;
            for (int i = 0; i < 4; i++) {
                double err = 1 / (1 + Math.exp(-(w1 * xs.get(i)[0] + w2 * xs.get(i)[1] + b))) - ys[i];
                g1 += err * xs.get(i)[0] / 4; g2 += err * xs.get(i)[1] / 4; gb += err / 4;
            }
            w1 -= g1; w2 -= g2; b -= gb;
        }
        double linear = 0;
        for (int i = 0; i < 4; i++) {
            double p = 1 / (1 + Math.exp(-(w1 * xs.get(i)[0] + w2 * xs.get(i)[1] + b)));
            linear += ys[i] == 1 ? -Math.log(p) : -Math.log(1 - p);
        }
        System.out.println("logistic regression after 3000 steps: loss " + f(linear / 4));

        System.out.println("gradient check, max relative error: backprop " + String.format(Locale.ROOT, "%.1e", maxRelativeError(t, xs, ys, gradient(t, xs, ys, false)))
            + ", without tanh' " + String.format(Locale.ROOT, "%.1e", maxRelativeError(t, xs, ys, gradient(t, xs, ys, true))));

        for (int step = 0; step <= 3000; step++) {
            if (Set.of(0, 100, 1000, 3000).contains(step)) System.out.printf("step %4d: loss %s%n", step, f(loss(t, xs, ys)));
            double[] g = gradient(t, xs, ys, false);
            for (int i = 0; i < t.length; i++) t[i] -= 1.0 * g[i];
        }
        for (double[] x : xs) System.out.println((int) x[0] + " xor " + (int) x[1] + " -> " + f(predict(t, x)));
    }
}
