import java.util.Arrays;
import java.util.Locale;
import java.util.Random;
import java.util.stream.Collectors;

public class Balls {
    // Throw n balls into n bins, one at a time. Each ball looks at d random bins and joins the least loaded.
    static int[] allocate(int n, int d, Random rnd) {
        int[] load = new int[n];
        for (int ball = 0; ball < n; ball++) {
            int best = rnd.nextInt(n);
            for (int k = 1; k < d; k++) {
                int other = rnd.nextInt(n);
                if (load[other] < load[best]) best = other;
            }
            load[best]++;
        }
        return load;
    }

    public static void main(String[] args) {
        int n = 1_000_000;
        System.out.println(String.format(Locale.ROOT, "n = %,d: ln n / ln ln n = %.2f, ln ln n / ln 2 = %.2f", n, Math.log(n) / Math.log(Math.log(n)), Math.log(Math.log(n)) / Math.log(2)));
        for (int d = 1; d <= 2; d++) {
            int[] load = allocate(n, d, new Random(1));
            int max = Arrays.stream(load).max().getAsInt();
            int[] counts = new int[max + 1];
            for (int l : load) counts[l]++;
            System.out.println("d = " + d + ": max load " + max + "; bins with load 0, 1, 2, ...: "
                + Arrays.stream(counts).mapToObj(String::valueOf).collect(Collectors.joining(" ")));
        }
    }
}
