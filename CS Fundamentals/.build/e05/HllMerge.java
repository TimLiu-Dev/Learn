import java.nio.charset.StandardCharsets;

// Merging HyperLogLogs: unique users per day, then per two days, without storing a single user id.
public class HllMerge {
    final int b, m;
    private final byte[] reg;

    HllMerge(int b) { this.b = b; m = 1 << b; reg = new byte[m]; }

    void add(String key) {
        long h = hash64(key);
        int j = (int) (h >>> (64 - b));                       // the first b bits pick a register
        long rest = h << b;                                   // the other 64 - b bits
        int rho = Math.min(Long.numberOfLeadingZeros(rest) + 1, 64 - b + 1);   // position of the first 1
        if (rho > reg[j]) reg[j] = (byte) rho;
    }

    // The union of two streams: keep the larger register, as if one sketch had seen both.
    HllMerge merge(HllMerge other) {
        if (other.b != b) throw new IllegalArgumentException("different sizes");
        HllMerge out = new HllMerge(b);
        for (int i = 0; i < m; i++) out.reg[i] = (byte) Math.max(reg[i], other.reg[i]);
        return out;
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
        HllMerge mon = new HllMerge(14), tue = new HllMerge(14);
        for (int i = 0; i < 60_000; i++) mon.add("user-" + i);           // Monday: users 0..59,999
        for (int i = 40_000; i < 100_000; i++) tue.add("user-" + i);     // Tuesday: users 40,000..99,999
        HllMerge both = mon.merge(tue);
        double inter = mon.estimate() + tue.estimate() - both.estimate(); // inclusion–exclusion
        System.out.println(String.format("monday   %8.0f  (exact  60000)", mon.estimate()));
        System.out.println(String.format("tuesday  %8.0f  (exact  60000)", tue.estimate()));
        System.out.println(String.format("either   %8.0f  (exact 100000)", both.estimate()));
        System.out.println(String.format("both     %8.0f  (exact  20000)", inter));
    }
}
