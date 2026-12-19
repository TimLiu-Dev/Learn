import java.util.Locale;
import java.util.Random;

public class Peeking {
    static final Random rnd = new Random(7);

    static double phi(double z) {                              // standard normal CDF, Simpson as in E31
        int n = 200;
        double h = z / n;
        double sum = 1.0 + Math.exp(-z * z / 2);
        for (int i = 1; i < n; i++) sum += (i % 2 == 1 ? 4 : 2) * Math.exp(-(i * h) * (i * h) / 2);
        return 0.5 + sum * h / 3 / Math.sqrt(2 * Math.PI);
    }

    static double pValue(int convA, int nA, int convB, int nB) {
        double pool = (double) (convA + convB) / (nA + nB);
        double se = Math.sqrt(pool * (1 - pool) * (1.0 / nA + 1.0 / nB));
        if (se == 0.0) return 1.0;
        return 2 * (1 - phi(Math.abs(((double) convB / nB - (double) convA / nA) / se)));
    }

    static int binomial(int n, double p) { int k = 0; for (int i = 0; i < n; i++) if (rnd.nextDouble() < p) k++; return k; }
    static String f(double x) { return String.format(Locale.ROOT, "%.3f", x); }

    // Users per arm to detect p1 → p2 with a two-sided 5% test and 80% power.
    static int sampleSize(double p1, double p2) {
        double zAlpha = 1.959964;                              // Φ⁻¹(0.975)
        double zPower = 0.841621;                              // Φ⁻¹(0.80)
        double d = p2 - p1;
        return (int) Math.ceil((zAlpha + zPower) * (zAlpha + zPower) * (p1 * (1 - p1) + p2 * (1 - p2)) / (d * d));
    }

    static double power(int n, double p1, double p2, int runs) {
        int significant = 0;
        for (int r = 0; r < runs; r++) if (pValue(binomial(n, p1), n, binomial(n, p2), n) < 0.05) significant++;
        return (double) significant / runs;
    }

    public static void main(String[] args) {
        int n = sampleSize(0.10, 0.11);
        System.out.println("1. To detect 10% → 11% you need " + n + " users per arm");
        System.out.println("2. Power by simulation (1000 experiments each, true lift 10% → 11%):");
        for (int size : new int[] {2000, n / 2, n})
            System.out.println("   " + String.format(Locale.ROOT, "%,6d", size) + " per arm: significant in " + f(power(size, 0.10, 0.11, 1000)));

        System.out.println("3. Peeking: 10,000 A/A tests (no real difference), 10,000 users per arm, checked every 500");
        int stoppedEarly = 0, atEnd = 0;
        for (int t = 0; t < 10_000; t++) {
            int a = 0, b = 0;
            boolean stopped = false;
            for (int look = 1; look <= 20; look++) {
                a += binomial(500, 0.1);
                b += binomial(500, 0.1);
                if (!stopped && pValue(a, look * 500, b, look * 500) < 0.05) stopped = true;
            }
            if (stopped) stoppedEarly++;
            if (pValue(a, 10_000, b, 10_000) < 0.05) atEnd++;
        }
        System.out.println("   'significant' at some look: " + f(stoppedEarly / 10_000.0) + "   significant at the planned end only: " + f(atEnd / 10_000.0));
    }
}
