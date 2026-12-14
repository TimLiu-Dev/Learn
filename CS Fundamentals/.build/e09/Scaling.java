import java.util.Locale;
import java.util.Random;

public class Scaling {
    static String f(double x) { return String.format(Locale.ROOT, "%.4f", x); }

    static double mse(double[] xs, double[] ys, double w, double b) {
        double sum = 0;
        for (int i = 0; i < xs.length; i++) { double e = w * xs[i] + b - ys[i]; sum += e * e; }
        return sum / xs.length;
    }

    // Gradient descent from (0, 0); returns the final {w, b}.
    static double[] descend(double[] xs, double[] ys, double lr, int steps) {
        double w = 0, b = 0;
        for (int s = 0; s < steps; s++) {
            double dw = 0, db = 0;
            for (int i = 0; i < xs.length; i++) {
                double err = w * xs[i] + b - ys[i];
                dw += 2 * err * xs[i] / xs.length;
                db += 2 * err / xs.length;
            }
            w -= lr * dw;
            b -= lr * db;
        }
        return new double[] {w, b};
    }

    public static void main(String[] args) {
        // 30 homes: size in square feet (600..3000), price in $1000s = 0.15 * size + 50 + noise
        Random rnd = new Random(7);
        double[] size = new double[30], price = new double[30];
        for (int i = 0; i < 30; i++) size[i] = 600 + 2400 * rnd.nextDouble();
        for (int i = 0; i < 30; i++) price[i] = 0.15 * size[i] + 50 + 40 * (rnd.nextDouble() - 0.5);

        // Raw feature: any learning rate above about 2.6e-7 blows up, so b barely moves.
        double[] raw = descend(size, price, 2e-7, 10_000);
        System.out.println("raw,    lr=2e-7, 10000 steps: w=" + f(raw[0]) + " b=" + f(raw[1]) + " mse=" + f(mse(size, price, raw[0], raw[1])));

        // Z-score scaling: z = (x - mean) / sd, with mean and sd from the training data.
        double mean = 0;
        for (double s : size) mean += s;
        mean /= size.length;
        double ss = 0;
        for (double s : size) ss += (s - mean) * (s - mean);
        double sd = Math.sqrt(ss / size.length);
        double[] z = new double[30];
        for (int i = 0; i < 30; i++) z[i] = (size[i] - mean) / sd;
        double[] scaled = descend(z, price, 0.1, 100);
        // Undo the scaling to read the weights in the original units.
        double w = scaled[0] / sd;
        double b = scaled[1] - scaled[0] * mean / sd;
        System.out.println("scaled, lr=0.1,  100 steps:   w=" + f(w) + " b=" + f(b) + " mse=" + f(mse(size, price, w, b)));
        System.out.println("mean=" + f(mean) + " sd=" + f(sd));
    }
}
