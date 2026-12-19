import java.util.Locale;
import java.util.Random;

public class Reproduce {
    static int maxLoad(int n, int d, Random rnd) {
        int[] load = new int[n];
        int max = 0;
        for (int ball = 0; ball < n; ball++) {
            int best = rnd.nextInt(n);
            for (int k = 1; k < d; k++) {
                int other = rnd.nextInt(n);
                if (load[other] < load[best]) best = other;
            }
            load[best]++;
            if (load[best] > max) max = load[best];
        }
        return max;
    }

    // E32's normal-approximation interval: mean ± 1.96 · s / √runs
    static String ci(int[] xs) {
        double mean = 0, ss = 0;
        for (int x : xs) mean += x;
        mean /= xs.length;
        for (int x : xs) ss += (x - mean) * (x - mean);
        double half = 1.96 * Math.sqrt(ss / (xs.length - 1)) / Math.sqrt(xs.length);
        return String.format(Locale.ROOT, "%5.2f [%5.2f, %5.2f]", mean, mean - half, mean + half);
    }

    public static void main(String[] args) {
        int runs = 30;
        System.out.println("     n  d   mean max load [95% CI]   range   prediction");
        for (int n : new int[] {1_000, 10_000, 100_000, 1_000_000}) {
            double lnn = Math.log(n);
            for (int d = 1; d <= 3; d++) {
                int[] xs = new int[runs];
                int min = Integer.MAX_VALUE, max = 0;
                for (int r = 0; r < runs; r++) {
                    xs[r] = maxLoad(n, d, new Random(r + 1L));                // seeds 1..30: every run can be redone
                    min = Math.min(min, xs[r]); max = Math.max(max, xs[r]);
                }
                double predicted = d == 1 ? lnn / Math.log(lnn) : Math.log(lnn) / Math.log(d);
                String label = d == 1 ? "ln n/ln ln n" : "ln ln n/ln " + d;
                System.out.println(String.format(Locale.ROOT, "%,9d  %d   %s   %d..%-3d  %.2f (%s)", n, d, ci(xs), min, max, predicted, label));
            }
        }
    }
}
