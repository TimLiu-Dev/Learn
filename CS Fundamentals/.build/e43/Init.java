import java.util.Locale;
import java.util.Random;

public class Init {
    static final int WIDTH = 256, BATCH = 100;

    static double std(double[] a) {
        double mean = 0, s = 0;
        for (double x : a) mean += x;
        mean /= a.length;
        for (double x : a) s += (x - mean) * (x - mean);
        return Math.sqrt(s / a.length);
    }

    // normalise each example's WIDTH values to mean 0 and standard deviation 1 (Layer Normalization, no gain or bias)
    static void layerNorm(double[] a) {
        for (int r = 0; r < BATCH; r++) {
            double[] row = java.util.Arrays.copyOfRange(a, r * WIDTH, (r + 1) * WIDTH);
            double mean = 0;
            for (double x : row) mean += x;
            mean /= WIDTH;
            double s = std(row);
            for (int c = 0; c < WIDTH; c++) a[r * WIDTH + c] = (a[r * WIDTH + c] - mean) / (s + 1e-5);
        }
    }

    // push a batch through 10 layers a = act(W a) and print the spread of the activations at some depths
    static void run(String name, double weightStd, boolean relu, boolean norm) {
        Random rnd = new Random(3);
        double[] a = new double[BATCH * WIDTH];
        for (int i = 0; i < a.length; i++) a[i] = rnd.nextGaussian();
        StringBuilder line = new StringBuilder(String.format(Locale.ROOT, "%-26s", name));
        for (int layer = 1; layer <= 10; layer++) {
            double[] w = new double[WIDTH * WIDTH];
            for (int i = 0; i < w.length; i++) w[i] = weightStd * rnd.nextGaussian();
            double[] z = new double[BATCH * WIDTH];
            for (int r = 0; r < BATCH; r++)
                for (int i = 0; i < WIDTH; i++) {
                    double ai = a[r * WIDTH + i];
                    for (int o = 0; o < WIDTH; o++) z[r * WIDTH + o] += ai * w[i * WIDTH + o];
                }
            if (norm) layerNorm(z);
            a = new double[z.length];
            for (int i = 0; i < z.length; i++) a[i] = relu ? Math.max(0.0, z[i]) : Math.tanh(z[i]);
            if (layer == 1 || layer == 2 || layer == 5 || layer == 10) line.append(String.format(Locale.ROOT, "%10.4f", std(a)));
        }
        int saturated = 0;
        for (double x : a) if (Math.abs(x) > 0.99) saturated++;
        System.out.println(line + (relu ? "" : String.format(Locale.ROOT, "   %3.0f%% saturated", saturated * 100.0 / a.length)));
    }

    public static void main(String[] args) {
        double xavier = 1 / Math.sqrt(WIDTH), he = Math.sqrt(2.0 / WIDTH);
        System.out.println("weights, activation          std of activations after layer 1, 2, 5, 10");
        run("N(0, 1), tanh", 1.0, false, false);
        run("N(0, 0.01²), tanh", 0.01, false, false);
        run("Xavier 1/sqrt(n), tanh", xavier, false, false);
        run("Xavier 1/sqrt(n), ReLU", xavier, true, false);
        run("He sqrt(2/n), ReLU", he, true, false);
        run("N(0, 0.01²), LN, ReLU", 0.01, true, true);
    }
}
