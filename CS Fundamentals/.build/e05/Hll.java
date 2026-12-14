import java.nio.charset.StandardCharsets;

// HyperLogLog (Flajolet et al. 2007): m = 2^b registers, each the longest run of leading zeros seen + 1.
public class Hll {
    final int b, m;
    private final byte[] reg;

    Hll(int b) { this.b = b; m = 1 << b; reg = new byte[m]; }

    void add(String key) {
        long h = hash64(key);
        int j = (int) (h >>> (64 - b));                       // the first b bits pick a register
        long rest = h << b;                                   // the other 64 - b bits
        int rho = Math.min(Long.numberOfLeadingZeros(rest) + 1, 64 - b + 1);   // position of the first 1
        if (rho > reg[j]) reg[j] = (byte) rho;
    }

    double estimate() {
        double alpha = switch (m) { case 16 -> 0.673; case 32 -> 0.697; case 64 -> 0.709; default -> 0.7213 / (1 + 1.079 / m); };
        double sum = 0;
        int zeros = 0;
        for (byte r : reg) { sum += Math.pow(2, -r); if (r == 0) zeros++; }
        double raw = alpha * m * m / sum;                     // a harmonic mean, scaled
        return raw <= 2.5 * m && zeros > 0 ? m * Math.log((double) m / zeros) : raw;   // small-range correction
    }

    static long hash64(String s) {                            // FNV-1a, then MurmurHash3's fmix64 (L56)
        long h = 0xcbf29ce484222325L;
        for (byte b : s.getBytes(StandardCharsets.UTF_8)) { h ^= b & 0xff; h *= 0x100000001b3L; }
        h ^= h >>> 33; h *= 0xff51afd7ed558ccdL;
        h ^= h >>> 33; h *= 0xc4ceb9fe1a85ec53L;
        return h ^ (h >>> 33);
    }

    public static void main(String[] args) {
        System.out.println("distinct     b=10 (1 KB) error    b=14 (16 KB) error");
        for (int n : new int[] {1_000, 10_000, 100_000, 1_000_000}) {
            Hll small = new Hll(10), big = new Hll(14);
            for (int i = 0; i < n; i++)
                for (int repeat = 0; repeat < 3; repeat++) { small.add("user-" + i); big.add("user-" + i); }   // every user shows up 3 times
            double e1 = small.estimate(), e2 = big.estimate();
            System.out.println(String.format("%-10d %10.0f %+6.2f%%  %10.0f %+6.2f%%", n, e1, 100 * (e1 - n) / n, e2, 100 * (e2 - n) / n));
        }
        System.out.println(String.format("expected standard error 1.04/sqrt(m): %.2f%% and %.2f%%", 104 / Math.sqrt(1024.0), 104 / Math.sqrt(16384.0)));
    }
}
