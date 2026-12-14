import java.util.Locale;
import java.util.function.LongSupplier;

public class ZoneMaps {
    // A zone map: the min and max of a column in every block of rows. Tiny, and built while writing.
    static final class ZoneMap {
        final int block;
        final long[] min, max;

        ZoneMap(long[] col) { this(col, 65_536); }

        ZoneMap(long[] col, int block) {
            this.block = block;
            int blocks = (col.length + block - 1) / block;
            min = new long[blocks]; max = new long[blocks];
            for (int b = 0; b < blocks; b++) {
                long lo = Long.MAX_VALUE, hi = Long.MIN_VALUE;
                for (int i = b * block; i < Math.min(col.length, (b + 1) * block); i++) { lo = Math.min(lo, col[i]); hi = Math.max(hi, col[i]); }
                min[b] = lo; max[b] = hi;
            }
        }

        boolean mayContain(int b, long lo, long hi) { return max[b] >= lo && min[b] <= hi; }
    }

    static long lastSum;
    static int lastRead;

    // SUM(amount) WHERE lo <= col <= hi, reading only the blocks the zone map can't rule out.
    static long sumWhere(long[] col, long[] amount, long lo, long hi, ZoneMap zm) {
        int block = zm != null ? zm.block : col.length;
        long s = 0;
        int read = 0;
        for (int b = 0; b < (col.length + block - 1) / block; b++) {
            if (zm != null && !zm.mayContain(b, lo, hi)) continue;                   // skipped without reading
            read++;
            for (int i = b * block; i < Math.min(col.length, (b + 1) * block); i++) if (col[i] >= lo && col[i] <= hi) s += amount[i];
        }
        lastSum = s; lastRead = read;
        return s;
    }

    static double bestMs(LongSupplier task) {
        double best = Double.MAX_VALUE;
        for (int run = 0; run < 15; run++) {
            long t = System.nanoTime();
            task.getAsLong();
            best = Math.min(best, (System.nanoTime() - t) / 1e6);
        }
        return best;
    }

    static int blocks;

    static void run(String name, long[] col, long[] amount, long lo, long hi, ZoneMap zm) {
        double full = bestMs(() -> sumWhere(col, amount, lo, hi, null));
        double skip = bestMs(() -> sumWhere(col, amount, lo, hi, zm));
        System.out.printf(Locale.ROOT, "%-28s sum %,13d  blocks read %3d of %d  %6.2f ms vs %6.2f ms full scan%n",
            name, lastSum, lastRead, blocks, skip, full);
    }

    public static void main(String[] args) {
        Events e = new Events(10_000_000);
        long[] ts = e.ts;
        long[] user = new long[e.n];
        for (int i = 0; i < e.n; i++) user[i] = e.user[i];
        ZoneMap tsMap = new ZoneMap(ts), userMap = new ZoneMap(user);
        blocks = tsMap.min.length;
        System.out.printf(Locale.ROOT, "%,d rows in %d blocks of 65,536; a zone map is %d longs per column%n", e.n, blocks, 2 * blocks);

        long day10 = Events.START + 10 * 86_400_000L;
        run("ts in one hour of day 10", ts, e.amount, day10, day10 + 3_600_000 - 1, tsMap);
        run("user = 42, arrival order", user, e.amount, 42, 42, userMap);

        // Sort the rows by user (a counting sort: users are 1..100,000) and build the zone map again.
        int[] start = new int[100_002];
        for (int u : e.user) start[u + 1]++;
        for (int u = 1; u < start.length; u++) start[u] += start[u - 1];
        long[] userSorted = new long[e.n], amountSorted = new long[e.n];
        for (int i = 0; i < e.n; i++) { int p = start[e.user[i]]++; userSorted[p] = user[i]; amountSorted[p] = e.amount[i]; }
        run("user = 42, sorted by user", userSorted, amountSorted, 42, 42, new ZoneMap(userSorted));
    }
}
