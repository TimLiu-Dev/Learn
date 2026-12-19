import java.util.Locale;

public class Steady {
    public static void main(String[] args) {
        double[] window = {10, 10, 10, 10, 12};          // the last 5 iterations, in ms
        double mean = 0, ss = 0;
        for (double x : window) mean += x;
        mean /= window.length;
        for (double x : window) ss += (x - mean) * (x - mean);
        double cov = Math.sqrt(ss / (window.length - 1)) / mean;
        System.out.println(String.format(Locale.ROOT, "%.3f %b", cov, cov < 0.02));
    }
}
