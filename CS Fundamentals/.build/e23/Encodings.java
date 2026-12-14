import java.util.Arrays;
import java.util.Locale;
import java.util.function.LongSupplier;

public class Encodings {
    static double mb(long bytes) { return bytes / 1e6; }

    static void row(String col, String enc, long plain, long encoded) {
        System.out.printf(Locale.ROOT, "%-8s %-30s %7.1f MB -> %6.1f MB  %5.1fx%n", col, enc, mb(plain), mb(encoded), (double) plain / encoded);
    }

    static void report(String name, LongSupplier task) {
        double best = Double.MAX_VALUE;
        long result = 0;
        for (int run = 0; run < 15; run++) {
            long t = System.nanoTime();
            result = task.getAsLong();
            best = Math.min(best, (System.nanoTime() - t) / 1e6);
        }
        System.out.printf(Locale.ROOT, "%-30s %7.1f ms  -> %,d%n", name, best, result);
    }

    public static void main(String[] args) {
        Events e = new Events(10_000_000);
        int n = e.n;

        // Strings as length + bytes (like Parquet's PLAIN byte arrays) vs a dictionary of 12 plus 4-bit codes.
        long plainCountry = 0, plainType = 0, dict = 0;
        for (int c : e.country) plainCountry += 4 + Events.COUNTRIES.get(c).length();
        for (int t : e.type) plainType += 4 + Events.TYPES.get(t).length();
        for (String c : Events.COUNTRIES) dict += 4 + c.length();
        int cBits = Codecs.width(Events.COUNTRIES.size() - 1L);
        row("country", "dictionary + " + cBits + "-bit codes", plainCountry, dict + n * cBits / 8L);
        int tBits = Codecs.width(Events.TYPES.size() - 1L);
        row("type", "dictionary + " + tBits + "-bit codes", plainType, n * tBits / 8L + 40);
        int uBits = Codecs.width(Arrays.stream(e.user).max().getAsInt());
        row("user", "bit-packed, " + uBits + " bits", 4L * n, ((long) n * uBits + 7) / 8);
        long[] deltas = new long[n];
        for (int i = 1; i < n; i++) deltas[i] = e.ts[i] - e.ts[i - 1];
        int dBits = Codecs.width(Arrays.stream(deltas).max().getAsLong());
        row("ts", "delta + " + dBits + "-bit packed", 8L * n, 8 + ((long) n * dBits + 7) / 8);
        Codecs.ForBlocks amountFor = new Codecs.ForBlocks(e.amount);
        row("amount", "frame of reference, 1024/block", 8L * n, amountFor.bytes());
        System.out.printf(Locale.ROOT, "amount: %d of %d blocks are all zero; the rest need up to %d bits%n",
            Arrays.stream(amountFor.widths).filter(w -> w == 0).count(), amountFor.widths.length, Arrays.stream(amountFor.widths).max().getAsInt());

        // Order matters. Sorting the rows by one column helps that column and the columns that follow it.
        int[] sortedCountry = e.country.clone();
        Arrays.sort(sortedCountry);
        System.out.printf(Locale.ROOT, "country runs: %,d in arrival order, %,d once sorted%n", Codecs.runs(e.country), Codecs.runs(sortedCountry));
        long[] byType = new long[n];
        int k = 0;
        for (int t = 0; t < Events.TYPES.size(); t++) for (int i = 0; i < n; i++) if (e.type[i] == t) byType[k++] = e.amount[i];
        Codecs.ForBlocks sortedFor = new Codecs.ForBlocks(byType);
        System.out.printf(Locale.ROOT, "amount, rows sorted by type: %.1f MB, %d of %d blocks all zero%n",
            mb(sortedFor.bytes()), Arrays.stream(sortedFor.widths).filter(w -> w == 0).count(), sortedFor.widths.length);

        // Scan speed: summing a column straight from its encoded form.
        long[] packedTs = Codecs.pack(deltas, dBits);
        report("SUM(amount) plain long[]", () -> { long s = 0; for (long a : e.amount) s += a; return s; });
        report("SUM(amount) from FOR blocks", amountFor::sum);
        report("MAX(ts) plain long[]", () -> { long m = 0; for (long t : e.ts) m = Math.max(m, t); return m; });
        report("MAX(ts) by decoding deltas", () -> { long t = e.ts[0]; for (int i = 1; i < n; i++) t += Codecs.get(packedTs, dBits, i); return t; });
    }
}
