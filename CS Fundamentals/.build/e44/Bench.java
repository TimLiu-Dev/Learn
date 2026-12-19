import java.util.Arrays;
import java.util.Locale;
import java.util.Random;

public class Bench {
    static int allocateMax(int n, int d, Random rnd) {
        int[] load = new int[n];
        int max = 0;
        for (int ball = 0; ball < n; ball++) {
            int best = rnd.nextInt(n);
            for (int k = 1; k < d; k++) {
                int other = rnd.nextInt(n);
                if (load[other] < load[best]) best = other;
            }
            if (++load[best] > max) max = load[best];
        }
        return max;
    }

    static double mean(double[] xs) { double s = 0; for (double x : xs) s += x; return s / xs.length; }

    static double sd(double[] xs) { double m = mean(xs), s = 0; for (double x : xs) s += (x - m) * (x - m); return Math.sqrt(s / (xs.length - 1)); }

    // Georges et al.: steady state starts once the coefficient of variation of the last k iterations is below the threshold
    static int steadyStart(double[] t, int k, double threshold) {
        for (int i = k - 1; i < t.length; i++) {
            double[] w = Arrays.copyOfRange(t, i - k + 1, i + 1);
            if (sd(w) / mean(w) < threshold) return i - k + 1;
        }
        return -1;
    }

    public static void main(String[] args) {
        int n = 1_000_000, iters = 40, k = 5;
        double[][] ms = new double[3][iters];
        long sink = 0;                                                   // use every result, so the JIT can't drop the work (L16)
        for (int i = 0; i < iters; i++)
            for (int d = 1; d <= 2; d++) {                               // interleave d = 1 and d = 2, so drift hits both alike
                long t0 = System.nanoTime();
                sink += allocateMax(n, d, new Random(i));
                ms[d][i] = (System.nanoTime() - t0) / 1e6;
            }
        double[][] steady = new double[3][];
        for (int d = 1; d <= 2; d++) {
            StringBuilder first = new StringBuilder();
            for (int i = 0; i < 6; i++) first.append(String.format(Locale.ROOT, " %.1f", ms[d][i]));
            int s = steadyStart(ms[d], k, 0.02);
            if (s < 0) s = iters - 10;                                   // never settled: keep the last 10 and say so
            steady[d] = Arrays.copyOfRange(ms[d], s, iters);
            double m = mean(steady[d]), half = 1.96 * sd(steady[d]) / Math.sqrt(steady[d].length);
            System.out.println(String.format(Locale.ROOT, "d = %d: first iterations (ms)%s ...; steady from iteration %d: mean %.2f ms, 95%% CI [%.2f, %.2f], n = %d",
                d, first, s, m, m - half, m + half, steady[d].length));
        }
        // bootstrap the ratio of means (E32): resample each side's steady iterations with replacement
        Random rnd = new Random(7);
        double[] ratios = new double[2000];
        for (int r = 0; r < ratios.length; r++) {
            double a = 0, b = 0;
            for (int j = 0; j < steady[2].length; j++) a += steady[2][rnd.nextInt(steady[2].length)];
            for (int j = 0; j < steady[1].length; j++) b += steady[1][rnd.nextInt(steady[1].length)];
            ratios[r] = (a / steady[2].length) / (b / steady[1].length);
        }
        Arrays.sort(ratios);
        System.out.println(String.format(Locale.ROOT, "time ratio d=2 / d=1: %.3f, bootstrap 95%% CI [%.3f, %.3f]   (sink %d)",
            mean(steady[2]) / mean(steady[1]), ratios[49], ratios[1949], sink));
    }
}
