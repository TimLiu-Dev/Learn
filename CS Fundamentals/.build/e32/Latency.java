import java.util.Arrays;
import java.util.Locale;
import java.util.Random;

public class Latency {
    static final Random rnd = new Random(28);

    // Nearest-rank percentile: the smallest value with at least q of the data at or below it.
    static double percentile(double[] sorted, double q) { return sorted[Math.max(0, (int) Math.ceil(q * sorted.length) - 1)]; }

    // One request: usually 5 ms plus an exponential wait (mean 15 ms); 2% of the time a 1-second stall.
    static double request(double stallRate) {
        return rnd.nextDouble() < stallRate ? 1000.0 + 200 * rnd.nextDouble() : 5 - 15 * Math.log(1 - rnd.nextDouble());
    }

    static String f(double x) { return String.format(Locale.ROOT, "%7.1f", x); }
    static double[] sorted(double[] xs) { double[] s = xs.clone(); Arrays.sort(s); return s; }
    static double[] concat(double[] a, double[] b) { double[] r = Arrays.copyOf(a, a.length + b.length); System.arraycopy(b, 0, r, a.length, b.length); return r; }

    static void summary(String name, double[] xs) {
        double[] s = sorted(xs);
        System.out.println("   " + String.format("%-9s", name) + " mean " + f(Arrays.stream(xs).average().orElseThrow()) + "   p50 " + f(percentile(s, 0.50)) + "   p90 " + f(percentile(s, 0.90)) + "   p99 " + f(percentile(s, 0.99)) + "   max " + f(s[s.length - 1]));
    }

    public static void main(String[] args) {
        System.out.println("Latencies in ms, 10,000 requests per server");
        double[] a = new double[10_000], b = new double[10_000];
        for (int i = 0; i < a.length; i++) a[i] = request(0.02);                 // server A: 2% stalls
        for (int i = 0; i < b.length; i++) b[i] = request(0.0);                  // server B: healthy
        summary("server A", a);
        summary("server B", b);
        summary("both", concat(a, b));
        double avgP99 = (percentile(sorted(a), 0.99) + percentile(sorted(b), 0.99)) / 2;
        System.out.println("   average of the two p99s " + f(avgP99) + "   real p99 of all requests " + f(percentile(sorted(concat(a, b)), 0.99)));
        double[] page = new double[10_000];                                       // a page waits for 20 calls to server A
        int stalled = 0;
        for (int i = 0; i < page.length; i++) {
            double worst = 0;
            for (int c = 0; c < 20; c++) worst = Math.max(worst, request(0.02));
            page[i] = worst;
            if (worst >= 1000) stalled++;
        }
        System.out.println("   a page that makes 20 calls to A: p50 " + f(percentile(sorted(page), 0.50)) + "   share of pages hitting a stall " + String.format(Locale.ROOT, "%.3f", stalled / 10_000.0));
    }
}
