import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.Set;

public class Spiral {
    // The same 2-H-1 network as Xor, with 16 hidden units.
    static final int H = 16;

    static double predict(double[] t, double[] x) {
        double z = t[4 * H];
        for (int j = 0; j < H; j++) z += t[3 * H + j] * Math.tanh(t[2 * j] * x[0] + t[2 * j + 1] * x[1] + t[2 * H + j]);
        return 1 / (1 + Math.exp(-z));
    }

    static double[] gradient(double[] t, List<double[]> xs, int[] ys) {
        double[] g = new double[t.length];
        for (int i = 0; i < xs.size(); i++) {
            double[] x = xs.get(i);
            double[] h = new double[H];
            for (int j = 0; j < H; j++) h[j] = Math.tanh(t[2 * j] * x[0] + t[2 * j + 1] * x[1] + t[2 * H + j]);
            double z = t[4 * H];
            for (int j = 0; j < H; j++) z += t[3 * H + j] * h[j];
            double dz = (1 / (1 + Math.exp(-z)) - ys[i]) / xs.size();
            g[4 * H] += dz;
            for (int j = 0; j < H; j++) {
                g[3 * H + j] += dz * h[j];
                double da = dz * t[3 * H + j] * (1 - h[j] * h[j]);
                g[2 * j] += da * x[0];
                g[2 * j + 1] += da * x[1];
                g[2 * H + j] += da;
            }
        }
        return g;
    }

    // Two interleaved spirals: class c winds from the centre, half a turn apart.
    static void spirals(int n, Random rnd, List<double[]> xs, List<Integer> ys) {
        for (int i = 0; i < n; i++) {
            int c = i % 2;
            double r = 0.1 + 0.9 * rnd.nextDouble();
            double angle = 3 * Math.PI * r + c * Math.PI + 0.3 * (rnd.nextDouble() - 0.5);
            xs.add(new double[] {r * Math.sin(angle), r * Math.cos(angle)});
            ys.add(c);
        }
    }

    static double accuracy(double[] t, List<double[]> xs, List<Integer> ys) {
        int right = 0;
        for (int i = 0; i < xs.size(); i++) if ((predict(t, xs.get(i)) >= 0.5) == (ys.get(i) == 1)) right++;
        return right / (double) xs.size();
    }

    public static void main(String[] args) {
        Random rnd = new Random(2);
        List<double[]> trX = new ArrayList<>(), teX = new ArrayList<>();
        List<Integer> trY = new ArrayList<>(), teY = new ArrayList<>();
        spirals(200, rnd, trX, trY);
        spirals(200, rnd, teX, teY);

        // Baseline: E09's logistic regression, a straight line through the plane.
        double w1 = 0, w2 = 0, b = 0;
        for (int s = 0; s < 3000; s++) {
            double g1 = 0, g2 = 0, gb = 0;
            for (int i = 0; i < trX.size(); i++) {
                double err = 1 / (1 + Math.exp(-(w1 * trX.get(i)[0] + w2 * trX.get(i)[1] + b))) - trY.get(i);
                g1 += err * trX.get(i)[0] / trX.size(); g2 += err * trX.get(i)[1] / trX.size(); gb += err / trX.size();
            }
            w1 -= g1; w2 -= g2; b -= gb;
        }
        int lineRight = 0;
        for (int i = 0; i < teX.size(); i++) if ((w1 * teX.get(i)[0] + w2 * teX.get(i)[1] + b >= 0) == (teY.get(i) == 1)) lineRight++;
        System.out.println(String.format(Locale.ROOT, "logistic regression: test accuracy %.3f", lineRight / (double) teX.size()));

        double[] t = new double[4 * H + 1];
        for (int i = 0; i < t.length; i++) t[i] = (i < 2 * H || (i >= 3 * H && i < 4 * H)) ? 2 * rnd.nextDouble() - 1 : 0.0;
        int[] ys = trY.stream().mapToInt(Integer::intValue).toArray();
        for (int step = 1; step <= 10000; step++) {
            double[] g = gradient(t, trX, ys);
            for (int i = 0; i < t.length; i++) t[i] -= 1.0 * g[i];
            if (Set.of(100, 1000, 3000, 10000).contains(step)) System.out.println(String.format(Locale.ROOT,
                "step %4d: train accuracy %.3f  test accuracy %.3f", step, accuracy(t, trX, trY), accuracy(t, teX, teY)));
        }
        // The learned regions: '#' where the network says class 1, '.' for class 0.
        for (int row = 0; row < 13; row++) {
            double y = 1 - row / 6.0;
            StringBuilder line = new StringBuilder();
            for (int col = 0; col < 33; col++) line.append(predict(t, new double[] {-1 + col / 16.0, y}) >= 0.5 ? "#" : ".");
            System.out.println(line);
        }
    }
}
