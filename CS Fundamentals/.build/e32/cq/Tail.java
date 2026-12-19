import java.util.Arrays;
import java.util.Locale;

public class Tail {
    public static void main(String[] args) {
        double[] ms = {10, 11, 12, 13, 14, 15, 16, 17, 18, 1000};   // sorted response times
        double mean = Arrays.stream(ms).average().orElseThrow();
        double p50 = ms[(int) Math.ceil(0.50 * ms.length) - 1];      // nearest rank
        double p90 = ms[(int) Math.ceil(0.90 * ms.length) - 1];
        System.out.println(String.format(Locale.ROOT, "mean %.1f p50 %.1f p90 %.1f", mean, p50, p90));
    }
}
