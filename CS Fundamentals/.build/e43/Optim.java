import java.util.Locale;
import java.util.Random;

public class Optim {
    // y = 3*x1 + 5*x2 + noise, where x1 is 100 times larger than x2: a long, narrow valley
    static final int n = 1000;
    static final double[] x1 = new double[n], x2 = new double[n], y = new double[n];

    static double loss(double[] w) {
        double s = 0;
        for (int i = 0; i < n; i++) { double e = w[0] * x1[i] + w[1] * x2[i] - y[i]; s += e * e; }
        return s / n;
    }

    // gradient of the mean squared error on one minibatch of example indices
    static double[] grad(double[] w, int[] batch) {
        double[] g = new double[2];
        for (int i : batch) {
            double e = w[0] * x1[i] + w[1] * x2[i] - y[i];
            g[0] += 2 * e * x1[i] / batch.length; g[1] += 2 * e * x2[i] / batch.length;
        }
        return g;
    }

    static void run(String name, boolean adam, double lr, int batchSize) {
        double[] w = new double[2], m = new double[2], v = new double[2];
        Random pick = new Random(2);
        StringBuilder report = new StringBuilder();
        for (int t = 1; t <= 1000; t++) {
            int[] batch = new int[batchSize];
            for (int k = 0; k < batchSize; k++) batch[k] = batchSize == n ? k : pick.nextInt(n);
            double[] g = grad(w, batch);
            for (int j = 0; j < 2; j++) {
                if (!adam) { w[j] -= lr * g[j]; continue; }
                m[j] = 0.9 * m[j] + 0.1 * g[j];                                    // running mean of the gradient
                v[j] = 0.999 * v[j] + 0.001 * g[j] * g[j];                         // running mean of its square
                double mHat = m[j] / (1 - Math.pow(0.9, t)), vHat = v[j] / (1 - Math.pow(0.999, t));
                w[j] -= lr * mHat / (Math.sqrt(vHat) + 1e-8);                      // a step of about lr, per weight
            }
            if (t == 10 || t == 100 || t == 1000) report.append(String.format(Locale.ROOT, "%11.4g", loss(w)));
        }
        System.out.println(String.format(Locale.ROOT, "%-5s lr %-6s batch %4d |%s | w = %.3f, %.3f", name, lr, batchSize, report, w[0], w[1]));
    }

    public static void main(String[] args) {
        Random rnd = new Random(1);
        for (int i = 0; i < n; i++) x1[i] = 10 * rnd.nextGaussian();
        for (int i = 0; i < n; i++) x2[i] = 0.1 * rnd.nextGaussian();
        for (int i = 0; i < n; i++) y[i] = 3 * x1[i] + 5 * x2[i] + 0.1 * rnd.nextGaussian();
        System.out.println("                               loss after 10, 100, 1000 steps");
        run("SGD", false, 0.005, 32);
        run("SGD", false, 0.011, 32);
        run("Adam", true, 0.05, 32);
        run("Adam", true, 0.05, 1);
        run("Adam", true, 0.05, 1000);
    }
}
