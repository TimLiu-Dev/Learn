import java.util.Locale;
import java.util.Random;
import java.util.function.DoubleSupplier;

public class Distributions {
    static final Random rnd = new Random(32);

    static double bernoulli(double p) { return rnd.nextDouble() < p ? 1 : 0; }
    static double binomial(int n, double p) { double s = 0; for (int i = 0; i < n; i++) s += bernoulli(p); return s; }
    static double geometric(double p) { int k = 1; while (rnd.nextDouble() >= p) k++; return k; }   // trials until the first success
    static double poisson(double lambda) {                   // multiply uniforms until the product drops below e^-λ
        int k = 0;
        double prod = rnd.nextDouble();
        while (prod > Math.exp(-lambda)) { prod *= rnd.nextDouble(); k++; }
        return k;
    }
    static double exponential(double rate) { return -Math.log(1 - rnd.nextDouble()) / rate; }       // inverse of the CDF

    static String f(double x) { return String.format(Locale.ROOT, "%7.3f", x); }

    static void report(String name, double mean, double variance, DoubleSupplier draw) {
        int n = 100_000;
        double sum = 0, sumSq = 0;
        for (int i = 0; i < n; i++) { double x = draw.getAsDouble(); sum += x; sumSq += x * x; }
        double m = sum / n;
        double v = (sumSq - n * m * m) / (n - 1);
        System.out.println("   " + String.format("%-22s", name) + " mean " + f(m) + " (theory " + f(mean) + ")   variance " + f(v) + " (theory " + f(variance) + ")");
    }

    public static void main(String[] args) {
        System.out.println("1. 100,000 draws from each distribution");
        report("Bernoulli(0.3)", 0.3, 0.3 * 0.7, () -> bernoulli(0.3));
        report("binomial(20, 0.3)", 6.0, 20 * 0.3 * 0.7, () -> binomial(20, 0.3));
        report("geometric(0.2)", 5.0, 0.8 / 0.04, () -> geometric(0.2));
        report("Poisson(4)", 4.0, 4.0, () -> poisson(4.0));
        report("uniform(0, 1)", 0.5, 1.0 / 12, rnd::nextDouble);
        report("normal(0, 1)", 0.0, 1.0, rnd::nextGaussian);
        report("exponential(rate 2)", 0.5, 0.25, () -> exponential(2.0));

        System.out.println("2. Law of large numbers: the running mean of a fair die");
        long total = 0;
        int rolls = 0;
        for (int checkpoint : new int[] {10, 100, 1_000, 10_000, 100_000, 1_000_000}) {
            while (rolls < checkpoint) { total += rnd.nextInt(6) + 1; rolls++; }
            System.out.println("   after " + String.format(Locale.ROOT, "%,9d", rolls) + " rolls   mean " + f((double) total / rolls));
        }

        System.out.println("3. Central limit theorem: means of 30 exponential(1) draws, 10,000 times");
        double se = 1 / Math.sqrt(30.0);                     // σ / √n, with σ = 1
        int in1 = 0, in2 = 0, above = 0;
        for (int t = 0; t < 10_000; t++) {
            double s = 0;
            for (int i = 0; i < 30; i++) s += exponential(1.0);
            double m = s / 30;
            if (Math.abs(m - 1) < se) in1++;
            if (Math.abs(m - 1) < 1.96 * se) in2++;
            if (m > 1) above++;
        }
        System.out.println("   within 1 SE " + f(in1 / 10_000.0) + " (normal 0.683)   within 1.96 SE " + f(in2 / 10_000.0) + " (normal 0.950)   above the mean " + f(above / 10_000.0) + " (normal 0.500)");
    }
}
