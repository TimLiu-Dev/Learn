import java.util.Locale;
import java.util.Objects;
import java.util.Random;

public class Practice {
    static double exponential(Random rnd, double rate) {
        throw new UnsupportedOperationException("TODO: -ln(1 - U) / rate");
    }

    // Trials up to and including the first success.
    static int geometric(Random rnd, double p) {
        throw new UnsupportedOperationException("TODO: count trials until rnd.nextDouble() < p");
    }

    // {sample mean, sample variance}, dividing by n - 1.
    static double[] meanAndVariance(double[] xs) {
        throw new UnsupportedOperationException("TODO: mean, then the average squared distance from it");
    }

    // CHECKS
    static String f(double x) { return String.format(Locale.ROOT, "%.2f", x); }

    public static void main(String[] args) {
        check("mean and variance of a small sample", "5.00 4.57", () -> {
            double[] mv = meanAndVariance(new double[] {2, 4, 4, 4, 5, 5, 7, 9});
            return f(mv[0]) + " " + f(mv[1]); });
        check("exponential with rate 2 has mean 0.5 and variance 0.25", "0.50 0.25", () -> {
            Random rnd = new Random(1);
            double[] xs = new double[100_000];
            for (int i = 0; i < xs.length; i++) xs[i] = exponential(rnd, 2.0);
            double[] mv = meanAndVariance(xs);
            return f(mv[0]) + " " + f(mv[1]); });
        check("geometric with p 0.2 takes 5 trials on average", "5.0", () -> {
            Random rnd = new Random(3);
            double[] xs = new double[100_000];
            for (int i = 0; i < xs.length; i++) xs[i] = geometric(rnd, 0.2);
            return String.format(Locale.ROOT, "%.1f", meanAndVariance(xs)[0]); });
        check("a certain success takes exactly one trial", 1, () -> geometric(new Random(4), 1.0));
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

