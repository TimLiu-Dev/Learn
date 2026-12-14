import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Random;

public class LearningRate {
    static double mse(double[] xs, double[] ys, double w, double b) {
        double sum = 0;
        for (int i = 0; i < xs.length; i++) { double e = w * xs[i] + b - ys[i]; sum += e * e; }
        return sum / xs.length;
    }

    // Run plain gradient descent and report the loss after each checkpoint.
    static List<Double> descend(double[] xs, double[] ys, double lr, List<Integer> checkpoints) {
        double w = 0, b = 0;
        List<Double> losses = new ArrayList<>();
        for (int step = 1; step <= checkpoints.get(checkpoints.size() - 1); step++) {
            double dw = 0, db = 0;
            for (int i = 0; i < xs.length; i++) {
                double err = w * xs[i] + b - ys[i];
                dw += 2 * err * xs[i] / xs.length;
                db += 2 * err / xs.length;
            }
            w -= lr * dw;
            b -= lr * db;
            if (checkpoints.contains(step)) losses.add(mse(xs, ys, w, b));
        }
        return losses;
    }

    public static void main(String[] args) {
        Random rnd = new Random(42);           // the same 20 points as GradientDescent
        double[] xs = new double[20], ys = new double[20];
        for (int i = 0; i < 20; i++) xs[i] = i * 0.5;
        for (int i = 0; i < 20; i++) ys[i] = 3 * xs[i] + 2 + (rnd.nextDouble() * 2 - 1);
        List<Integer> checkpoints = List.of(10, 100, 1000);
        System.out.println("learning rate   mse@10        mse@100       mse@1000");
        for (double lr : new double[] {0.0001, 0.001, 0.01, 0.03, 0.035}) {
            StringBuilder cells = new StringBuilder();
            for (double loss : descend(xs, ys, lr, checkpoints))
                cells.append(String.format(Locale.ROOT, "%-14.4g", loss));
            System.out.println(String.format(Locale.ROOT, "%-15s %s", Double.toString(lr), cells).stripTrailing());
        }
    }
}
