package katas;

public class Hll {
    final int b, m;
    private final byte[] reg;

    public Hll(int b) { this.b = b; m = 1 << b; reg = new byte[m]; }

    public void add(String key) {
        long h = Hashing.hash64(key);
        int j = (int) (h >>> (64 - b));
        int rho = Math.min(Long.numberOfLeadingZeros(h << b) + 1, 64 - b + 1);
        if (rho > reg[j]) reg[j] = (byte) rho;
    }

    public Hll merge(Hll other) {
        if (other.b != b) throw new IllegalArgumentException("can only merge sketches of the same size");
        Hll out = new Hll(b);
        for (int i = 0; i < m; i++) out.reg[i] = (byte) Math.max(reg[i], other.reg[i]);
        return out;
    }

    public double estimate() {
        double alpha = switch (m) { case 16 -> 0.673; case 32 -> 0.697; case 64 -> 0.709; default -> 0.7213 / (1 + 1.079 / m); };
        double sum = 0;
        int zeros = 0;
        for (byte r : reg) { sum += Math.pow(2, -r); if (r == 0) zeros++; }
        double raw = alpha * m * m / sum;
        return raw <= 2.5 * m && zeros > 0 ? m * Math.log((double) m / zeros) : raw;
    }
}
