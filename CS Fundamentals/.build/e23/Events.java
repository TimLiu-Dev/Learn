import java.util.List;
import java.util.Random;

// Ten million web-shop events as columns, generated with a fixed seed so every run sees the same data.
final class Events {
    static final List<String> COUNTRIES = List.of("US", "IN", "BR", "DE", "GB", "FR", "JP", "CA", "AU", "MX", "ES", "NZ");
    private static final int[] COUNTRY_WEIGHTS = {30, 15, 10, 8, 8, 6, 6, 5, 4, 4, 3, 1};
    static final List<String> TYPES = List.of("view", "click", "cart", "purchase");
    private static final int[] TYPE_WEIGHTS = {70, 20, 6, 4};
    static final long START = 1_793_491_200_000L;                   // 2026-11-01T00:00:00Z in milliseconds

    final int n;
    final long[] ts;          // milliseconds, ascending: events arrive in time order
    final int[] user;         // 1..100,000
    final int[] country;      // index into COUNTRIES
    final int[] type;         // index into TYPES
    final long[] amount;      // cents; 0 unless the event is a purchase

    private static int pick(Random rnd, int[] weights) {
        int total = 0;
        for (int w : weights) total += w;
        int r = rnd.nextInt(total);
        for (int i = 0; i < weights.length; i++) { r -= weights[i]; if (r < 0) return i; }
        throw new IllegalStateException("unreachable");
    }

    Events(int n) { this(n, 7); }

    Events(int n, long seed) {
        this.n = n;
        ts = new long[n]; user = new int[n]; country = new int[n]; type = new int[n]; amount = new long[n];
        Random rnd = new Random(seed);
        long t = START;
        for (int i = 0; i < n; i++) {
            t += rnd.nextInt(519);
            ts[i] = t;
            user[i] = 1 + rnd.nextInt(100_000);
            country[i] = pick(rnd, COUNTRY_WEIGHTS);
            type[i] = pick(rnd, TYPE_WEIGHTS);
            amount[i] = type[i] == 3 ? 100L + rnd.nextInt(19_901) : 0L;
        }
    }
}
