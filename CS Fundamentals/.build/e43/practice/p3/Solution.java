import java.util.*;

public class Practice {
    static double[] softmax(double[] z) {
        double max = Arrays.stream(z).max().getAsDouble();     // shifting every logit leaves softmax unchanged
        double[] p = new double[z.length];
        double sum = 0;
        for (int i = 0; i < z.length; i++) { p[i] = Math.exp(z[i] - max); sum += p[i]; }
        for (int i = 0; i < z.length; i++) p[i] /= sum;
        return p;
    }

    static double crossEntropy(double[] z, int target) {
        return -Math.log(softmax(z)[target]);
    }

    static double[] gradient(double[] z, int target) {
        double[] g = softmax(z);
        g[target] -= 1.0;                                       // p - onehot
        return g;
    }

    // CHECKS
    static String f(double[] a) {
        StringBuilder sb = new StringBuilder();
        for (double x : a) sb.append(sb.length() == 0 ? "" : " ").append(String.format(Locale.ROOT, "%.6f", x));
        return sb.toString();
    }

    public static void main(String[] args) {
        check("softmax gives probabilities in logit order", "0.090031 0.244728 0.665241", () -> f(softmax(new double[] {1, 2, 3})));
        check("huge logits do not overflow", "0.500000 0.500000 0.000000", () -> f(softmax(new double[] {1000, 1000})) + " "
            + String.format(Locale.ROOT, "%.6f", crossEntropy(new double[] {1000, 0}, 0) + 0.0));   // + 0.0 turns -0.0 into 0.0
        check("equal logits cost ln of the vocabulary size", String.format(Locale.ROOT, "%.9f", Math.log(4)),
            () -> String.format(Locale.ROOT, "%.9f", crossEntropy(new double[4], 2)));
        check("the gradient is p minus one-hot", true, () -> {
            double[] z = {0.5, -1.0, 2.0, 0.0};
            double[] g = gradient(z, 1);
            double sum = 0;
            boolean ok = true;
            for (int i = 0; i < z.length; i++) {
                sum += g[i];
                double[] up = z.clone(), down = z.clone();
                up[i] += 1e-6; down[i] -= 1e-6;
                ok &= Math.abs((crossEntropy(up, 1) - crossEntropy(down, 1)) / 2e-6 - g[i]) < 1e-7;
            }
            return ok && Math.abs(sum) < 1e-12;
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
