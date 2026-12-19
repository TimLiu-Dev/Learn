import java.util.Arrays;
import java.util.Locale;
import java.util.Random;

public class Intervals {
    static final Random rnd = new Random(2032);

    // Φ(z), the standard normal CDF: ½ plus the area under the bell curve from 0 to z (Simpson, as in E31).
    static double phi(double z) {
        int n = 200;
        double h = z / n;
        double sum = 1.0 + Math.exp(-z * z / 2);
        for (int i = 1; i < n; i++) sum += (i % 2 == 1 ? 4 : 2) * Math.exp(-(i * h) * (i * h) / 2);
        return 0.5 + sum * h / 3 / Math.sqrt(2 * Math.PI);
    }

    static double mean(double[] xs) { double s = 0; for (double x : xs) s += x; return s / xs.length; }
    static double sd(double[] xs) { double m = mean(xs), s = 0; for (double x : xs) s += (x - m) * (x - m); return Math.sqrt(s / (xs.length - 1)); }
    static double median(double[] xs) {
        double[] s = xs.clone(); Arrays.sort(s); int n = s.length;
        return n % 2 == 1 ? s[n / 2] : (s[n / 2 - 1] + s[n / 2]) / 2;
    }

    // Two-sided p-value of a two-proportion z-test.
    static double pValue(int convA, int nA, int convB, int nB) {
        double pool = (double) (convA + convB) / (nA + nB);
        double se = Math.sqrt(pool * (1 - pool) * (1.0 / nA + 1.0 / nB));
        double z = ((double) convB / nB - (double) convA / nA) / se;
        return 2 * (1 - phi(Math.abs(z)));
    }

    static int binomial(int n, double p) { int k = 0; for (int i = 0; i < n; i++) if (rnd.nextDouble() < p) k++; return k; }
    static String f(double x) { return String.format(Locale.ROOT, "%.3f", x); }

    public static void main(String[] args) {
        System.out.println("1. Φ(1.96) = " + String.format(Locale.ROOT, "%.6f", phi(1.96)) + "   Φ(1) = " + String.format(Locale.ROOT, "%.6f", phi(1.0)));

        // 200 response times in ms: mostly fast, with a long tail
        double[] sample = new double[200];
        for (int i = 0; i < 200; i++) sample[i] = 20 * Math.exp(0.8 * rnd.nextGaussian());
        double m = mean(sample), se = sd(sample) / Math.sqrt(200.0);
        System.out.println("2. 200 latencies: mean " + f(m) + " ms, 95% CI " + f(m - 1.96 * se) + " to " + f(m + 1.96 * se) + " (mean ± 1.96·s/√n)");
        double[] boot = new double[2000];
        for (int b = 0; b < 2000; b++) {                                                          // resample with replacement
            double[] r = new double[200];
            for (int i = 0; i < 200; i++) r[i] = sample[rnd.nextInt(200)];
            boot[b] = median(r);
        }
        Arrays.sort(boot);
        System.out.println("   median " + f(median(sample)) + " ms, bootstrap 95% CI " + f(boot[49]) + " to " + f(boot[1949]) + " (2.5th and 97.5th percentile of 2000 resampled medians)");

        int covered = 0;
        for (int t = 0; t < 2000; t++) {
            double[] xs = new double[50];
            for (int i = 0; i < 50; i++) xs[i] = -Math.log(1 - rnd.nextDouble());              // exponential, true mean 1
            double half = 1.96 * sd(xs) / Math.sqrt(50.0);
            if (Math.abs(mean(xs) - 1) < half) covered++;
        }
        System.out.println("3. Coverage: 2000 intervals from 50 exponential draws each; " + f(covered / 2000.0) + " contain the true mean (aim 0.95)");

        System.out.println("4. A 2000 users, 200 convert; B 2000 users, 245 convert: p = " + f(pValue(200, 2000, 245, 2000)));
        int under5 = 0, under1 = 0, under50 = 0;
        for (int t = 0; t < 2000; t++) {
            double p = pValue(binomial(2000, 0.1), 2000, binomial(2000, 0.1), 2000);                // A/A: no real difference
            if (p < 0.05) under5++;
            if (p < 0.01) under1++;
            if (p < 0.5) under50++;
        }
        System.out.println("5. 2000 A/A tests (both 10%): p < 0.01 in " + f(under1 / 2000.0) + ", p < 0.05 in " + f(under5 / 2000.0) + ", p < 0.5 in " + f(under50 / 2000.0));
    }
}
