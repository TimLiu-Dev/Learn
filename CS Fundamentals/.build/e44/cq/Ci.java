import java.util.Locale;

public class Ci {
    public static void main(String[] args) {
        double[] ms = {10, 12, 14};                     // three benchmark runs, in ms
        double mean = (ms[0] + ms[1] + ms[2]) / 3;
        double ss = 0;
        for (double x : ms) ss += (x - mean) * (x - mean);
        double s = Math.sqrt(ss / (ms.length - 1));
        double half = 1.96 * s / Math.sqrt(ms.length);
        System.out.println(String.format(Locale.ROOT, "%.2f %.2f", mean - half, mean + half));
    }
}
