import java.util.Locale;
import java.util.Random;
import java.util.Set;

public class Logistic {
    static String f(double x) { return String.format(Locale.ROOT, "%.4f", x); }

    static double sigmoid(double z) { return 1 / (1 + Math.exp(-z)); }

    // Log loss (binary cross-entropy): -[y ln p + (1 - y) ln(1 - p)], averaged.
    static double logLoss(double[] p, int[] y) {
        double sum = 0;
        for (int i = 0; i < p.length; i++) sum -= y[i] == 1 ? Math.log(p[i]) : Math.log(1 - p[i]);
        return sum / p.length;
    }

    public static void main(String[] args) {
        // 200 points with 2 features. Positives (30%) sit around (2, 2), negatives around (0, 0),
        // with uniform noise of +-2 on each feature, so the two clouds overlap.
        Random rnd = new Random(48);
        int n = 200;
        int[] y = new int[n];
        double[] x1 = new double[n], x2 = new double[n];
        for (int i = 0; i < n; i++) {
            y[i] = rnd.nextDouble() < 0.3 ? 1 : 0;
            double c = y[i] == 1 ? 2.0 : 0.0;
            x1[i] = c + 4 * (rnd.nextDouble() - 0.5);
            x2[i] = c + 4 * (rnd.nextDouble() - 0.5);
        }

        double w1 = 0, w2 = 0, b = 0, lr = 0.5;
        double[] p = new double[n];
        for (int step = 0; step <= 1000; step++) {
            for (int i = 0; i < n; i++) p[i] = sigmoid(w1 * x1[i] + w2 * x2[i] + b);
            if (Set.of(0, 10, 100, 1000).contains(step)) System.out.printf("step %4d: log loss %s%n", step, f(logLoss(p, y)));
            // The gradient of log loss has the same shape as linear regression's: (p - y) * x
            double g1 = 0, g2 = 0, gb = 0;
            for (int i = 0; i < n; i++) {
                double err = p[i] - y[i];
                g1 += err * x1[i] / n;
                g2 += err * x2[i] / n;
                gb += err / n;
            }
            w1 -= lr * g1;
            w2 -= lr * g2;
            b -= lr * gb;
        }
        System.out.println("w1=" + f(w1) + " w2=" + f(w2) + " b=" + f(b));

        System.out.println("threshold  TP  FP  FN   TN  precision  recall  F1");
        for (double t : new double[] {0.1, 0.3, 0.5, 0.7, 0.9}) {
            int tp = 0, fp = 0, fn = 0, tn = 0;
            for (int i = 0; i < n; i++) {
                boolean predicted = p[i] >= t;
                if (predicted && y[i] == 1) tp++;
                else if (predicted) fp++;
                else if (y[i] == 1) fn++;
                else tn++;
            }
            double precision = (double) tp / (tp + fp);
            double recall = (double) tp / (tp + fn);
            double f1 = 2 * precision * recall / (precision + recall);
            System.out.println(String.format(Locale.ROOT, "%-9.1f %3d %3d %3d  %3d  %-9.3f  %-6.3f  %.3f", t, tp, fp, fn, tn, precision, recall, f1));
        }
    }
}
