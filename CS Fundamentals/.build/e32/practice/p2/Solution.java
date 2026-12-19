import java.util.Arrays;
import java.util.Locale;
import java.util.Objects;
import java.util.Random;
import java.util.function.ToDoubleFunction;

public class Practice {
    static double median(double[] xs) {
        double[] s = xs.clone();
        Arrays.sort(s);
        int n = s.length;
        return n % 2 == 1 ? s[n / 2] : (s[n / 2 - 1] + s[n / 2]) / 2;
    }

    static double mean(double[] xs) { return Arrays.stream(xs).average().orElseThrow(); }

    // 95% percentile bootstrap interval for stat, as {low, high}.
    static double[] bootstrapCI(double[] xs, ToDoubleFunction<double[]> stat, int resamples, Random rnd) {
        double[] stats = new double[resamples];
        for (int b = 0; b < resamples; b++) {
            double[] r = new double[xs.length];
            for (int i = 0; i < xs.length; i++) r[i] = xs[rnd.nextInt(xs.length)];      // with replacement
            stats[b] = stat.applyAsDouble(r);
        }
        Arrays.sort(stats);
        return new double[] {stats[(int) (0.025 * resamples)], stats[(int) (0.975 * resamples) - 1]};
    }

    // CHECKS
    static double[] sample(int n, long seed) { Random r = new Random(seed); double[] xs = new double[n]; for (int i = 0; i < n; i++) xs[i] = 10 + 5 * r.nextGaussian(); return xs; }

    public static void main(String[] args) {
        check("the interval contains the sample's own median", true, () -> {
            double[] xs = sample(100, 1), ci = bootstrapCI(xs, Practice::median, 2000, new Random(2));
            return ci[0] <= median(xs) && median(xs) <= ci[1]; });
        check("the interval has a real width", true, () -> {
            double[] ci = bootstrapCI(sample(100, 1), Practice::median, 2000, new Random(2));
            return ci[1] - ci[0] > 0.5; });
        check("four times the data gives about half the width", true, () -> {
            double[] a = bootstrapCI(sample(100, 3), Practice::mean, 2000, new Random(4));
            double[] b = bootstrapCI(sample(400, 3), Practice::mean, 2000, new Random(4));
            return Math.abs((a[1] - a[0]) / (b[1] - b[0]) - 2.0) < 0.4; });
        check("identical values give a zero-width interval", "[7.0, 7.0]", () -> {
            double[] xs = new double[20]; Arrays.fill(xs, 7.0);
            return Arrays.toString(bootstrapCI(xs, Practice::median, 200, new Random(7))); });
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

