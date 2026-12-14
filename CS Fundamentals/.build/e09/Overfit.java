import java.util.List;
import java.util.Locale;
import java.util.Random;

public class Overfit {
    static String f(double x) { return String.format(Locale.ROOT, "%.4f", x); }

    record Data(double[] x, double[] y) {}

    static double[] features(double x, int degree) {
        double[] phi = new double[degree + 1];
        for (int p = 0; p <= degree; p++) phi[p] = Math.pow(x, p);
        return phi;
    }

    static double predict(double[] w, double x) {
        double s = 0;
        for (int p = 0; p < w.length; p++) s += w[p] * Math.pow(x, p);
        return s;
    }

    static double mse(double[] w, Data d) {
        double s = 0;
        for (int i = 0; i < d.x().length; i++) { double e = predict(w, d.x()[i]) - d.y()[i]; s += e * e; }
        return s / d.x().length;
    }

    // Least squares with an L2 penalty: solve (X^T X / n + lambda * I) w = X^T y / n.
    // The bias w[0] is not penalised. Gaussian elimination with partial pivoting.
    static double[] fit(Data d, int degree, double lambda) {
        int k = degree + 1, n = d.x().length;
        double[][] a = new double[k][k + 1];          // augmented matrix [A | rhs]
        for (int i = 0; i < n; i++) {
            double[] phi = features(d.x()[i], degree);
            for (int r = 0; r < k; r++) {
                for (int c = 0; c < k; c++) a[r][c] += phi[r] * phi[c] / n;
                a[r][k] += phi[r] * d.y()[i] / n;
            }
        }
        for (int r = 1; r < k; r++) a[r][r] += lambda;
        for (int col = 0; col < k; col++) {
            int pivot = col;
            for (int r = col + 1; r < k; r++) if (Math.abs(a[r][col]) > Math.abs(a[pivot][col])) pivot = r;
            double[] tmp = a[col]; a[col] = a[pivot]; a[pivot] = tmp;
            for (int r = col + 1; r < k; r++) {
                double m = a[r][col] / a[col][col];
                for (int c = col; c <= k; c++) a[r][c] -= m * a[col][c];
            }
        }
        double[] w = new double[k];
        for (int r = k - 1; r >= 0; r--) {
            double s = a[r][k];
            for (int c = r + 1; c < k; c++) s -= a[r][c] * w[c];
            w[r] = s / a[r][r];
        }
        return w;
    }

    public static void main(String[] args) {
        // 30 noisy samples of sin(pi x) on [-1, 1], already in random order, split 10 / 10 / 10.
        Random rnd = new Random(3);
        double[] xs = new double[30], ys = new double[30];
        for (int i = 0; i < 30; i++) xs[i] = 2 * rnd.nextDouble() - 1;
        for (int i = 0; i < 30; i++) ys[i] = Math.sin(Math.PI * xs[i]) + 0.6 * (rnd.nextDouble() - 0.5);
        Data train = slice(xs, ys, 0), valid = slice(xs, ys, 10), test = slice(xs, ys, 20);

        System.out.println("degree  train mse  valid mse");
        for (int degree : new int[] {1, 3, 5, 9}) {
            double[] w = fit(train, degree, 0);
            System.out.println(String.format(Locale.ROOT, "%-7d %-10s %s", degree, f(mse(w, train)), f(mse(w, valid))));
        }

        List<Double> lambdas = List.of(0.0, 1e-6, 1e-4, 1e-2, 1.0);
        System.out.println("degree 9 with L2: lambda  train mse  valid mse  sum of w^2");
        for (double lambda : lambdas) {
            double[] w = fit(train, 9, lambda);
            double norm = 0;
            for (int p = 1; p < w.length; p++) norm += w[p] * w[p];
            System.out.println(String.format(Locale.ROOT, "%-24s %-10s %-10s %.1f", Double.toString(lambda), f(mse(w, train)), f(mse(w, valid)), norm));
        }

        // Pick the lambda with the lowest validation error, then touch the test set exactly once.
        double best = lambdas.get(0);
        for (double lambda : lambdas) if (mse(fit(train, 9, lambda), valid) < mse(fit(train, 9, best), valid)) best = lambda;
        System.out.println("chosen lambda=" + best + "  test mse=" + f(mse(fit(train, 9, best), test)));

        // Data leakage: half the validation rows are copies of training rows (a merged export
        // listed some rows twice, and the split was done after merging).
        double[] lx = new double[10], ly = new double[10];
        for (int i = 0; i < 10; i++) {
            lx[i] = i < 5 ? valid.x()[i] : train.x()[i];
            ly[i] = i < 5 ? valid.y()[i] : train.y()[i];
        }
        Data leakyValid = new Data(lx, ly);
        System.out.println("degree  clean valid  leaky valid  test");
        for (int degree : new int[] {1, 3, 5, 9}) {
            double[] w = fit(train, degree, 1e-6);
            System.out.println(String.format(Locale.ROOT, "%-7d %-12s %-12s %s", degree, f(mse(w, valid)), f(mse(w, leakyValid)), f(mse(w, test))));
        }
    }

    static Data slice(double[] xs, double[] ys, int from) {
        return new Data(java.util.Arrays.copyOfRange(xs, from, from + 10), java.util.Arrays.copyOfRange(ys, from, from + 10));
    }
}
