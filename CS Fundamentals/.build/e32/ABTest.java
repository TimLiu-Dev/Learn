import java.util.Locale;
import java.util.Random;

public class ABTest {
    static double density(double z) { return Math.exp(-z * z / 2) / Math.sqrt(2 * Math.PI); }

    static double phi(double z) {                                   // Simpson from 0 to z (E31)
        int n = 200;
        double h = z / n;
        double sum = density(0.0) + density(z);
        for (int i = 1; i < n; i++) sum += (i % 2 == 1 ? 4 : 2) * density(i * h);
        return 0.5 + sum * h / 3;
    }

    static double quantile(double p) {                              // Φ⁻¹(p) by Newton's method (E31): Φ' = density
        double z = 0.0;
        for (int k = 0; k < 50; k++) {
            double step = (phi(z) - p) / density(z);
            z -= step;
            if (Math.abs(step) < 1e-12) return z;
        }
        throw new IllegalStateException("no convergence for p = " + p);
    }

    record Result(double rateA, double rateB, double diff, double low, double high, double z, double p) {}

    static Result analyse(int convA, int nA, int convB, int nB, double alpha) {
        double a = (double) convA / nA, b = (double) convB / nB;
        double pool = (double) (convA + convB) / (nA + nB);
        double z = (b - a) / Math.sqrt(pool * (1 - pool) * (1.0 / nA + 1.0 / nB));   // test: pooled, assumes no difference
        double p = 2 * (1 - phi(Math.abs(z)));
        double se = Math.sqrt(a * (1 - a) / nA + b * (1 - b) / nB);                 // interval: unpooled
        double zc = quantile(1 - alpha / 2);
        return new Result(a, b, b - a, b - a - zc * se, b - a + zc * se, z, p);
    }
    static Result analyse(int convA, int nA, int convB, int nB) { return analyse(convA, nA, convB, nB, 0.05); }

    static int sampleSize(double p1, double p2, double alpha, double power) {
        double z = quantile(1 - alpha / 2) + quantile(power);
        return (int) Math.ceil(z * z * (p1 * (1 - p1) + p2 * (1 - p2)) / ((p2 - p1) * (p2 - p1)));
    }

    static final Random rnd = new Random(2026);
    static int binomial(int n, double p) { int k = 0; for (int i = 0; i < n; i++) if (rnd.nextDouble() < p) k++; return k; }
    static String f(double x, int d) { return String.format(Locale.ROOT, "%." + d + "f", x); }
    static String f(double x) { return f(x, 4); }
    static int failures = 0;
    static void check(String name, boolean ok) { System.out.println((ok ? "PASS" : "FAIL") + " " + name); if (!ok) failures++; }

    public static void main(String[] args) {
        System.out.println("z for 97.5% = " + f(quantile(0.975), 6) + "   z for 80% = " + f(quantile(0.80), 6));
        Result r = analyse(410, 4000, 480, 4000);
        System.out.println("A " + f(r.rateA()) + "  B " + f(r.rateB()) + "  difference " + f(r.diff()) + "  95% CI [" + f(r.low()) + ", " + f(r.high()) + "]  z " + f(r.z(), 2) + "  p " + f(r.p()));
        int n = sampleSize(0.10, 0.12, 0.05, 0.8);
        System.out.println("Plan: detect 10% → 12% at 5% significance with 80% power: " + n + " users per arm");

        int falsePositives = 0;
        for (int t = 0; t < 4000; t++) if (analyse(binomial(n, 0.10), n, binomial(n, 0.10), n).p() < 0.05) falsePositives++;
        double fpr = falsePositives / 4000.0;
        System.out.println("4000 A/A tests at the planned size: false-positive rate " + f(fpr, 3));
        check("false-positive rate is 5% within sampling noise (0.043 to 0.057)", Math.abs(fpr - 0.05) < 0.007);

        int hits = 0;
        for (int t = 0; t < 1000; t++) if (analyse(binomial(n, 0.10), n, binomial(n, 0.12), n).p() < 0.05) hits++;
        double power = hits / 1000.0;
        System.out.println("1000 A/B tests with a real 10% → 12% lift: power " + f(power, 3));
        check("power is 80% within sampling noise (0.76 to 0.84)", Math.abs(power - 0.80) < 0.04);

        int peeked = 0;
        for (int t = 0; t < 4000; t++) {
            int a = 0, b = 0;
            boolean stopped = false;
            for (int look = 1; look <= 10; look++) {
                int m = n / 10;
                a += binomial(m, 0.10); b += binomial(m, 0.10);
                if (!stopped && analyse(a, look * m, b, look * m).p() < 0.05) stopped = true;
            }
            if (stopped) peeked++;
        }
        System.out.println("4000 new A/A tests, each checked 10 times and stopped at the first p < 0.05: false-positive rate " + f(peeked / 4000.0, 3));
        check("peeking inflates the false-positive rate above 10%", peeked / 4000.0 > 0.10);
        System.out.println(failures == 0 ? "ALL PASS" : failures + " FAILED");
    }
}
