import java.util.*;
import java.util.function.LongSupplier;

public class Layout {
    // One row as an object: what an ORM or a List<Event> gives you.
    record Event(long ts, int user, String country, String type, long amount) {}

    static void report(String name, LongSupplier task) {
        double best = Double.MAX_VALUE;
        long result = 0;
        for (int run = 0; run < 15; run++) {                           // early runs warm up the JIT (L16)
            long t = System.nanoTime();
            result = task.getAsLong();
            best = Math.min(best, (System.nanoTime() - t) / 1e6);
        }
        System.out.printf(Locale.ROOT, "%-34s %8.1f ms   sum %,d%n", name, best, result);
    }

    // Positions where col[i] == code: a selection vector.
    static int[] select(int[] col, int code) {
        int[] out = new int[col.length];
        int k = 0;
        for (int i = 0; i < col.length; i++) if (col[i] == code) out[k++] = i;
        return Arrays.copyOf(out, k);
    }

    // Keep only the positions whose value in a second column matches.
    static int[] refine(int[] col, int[] positions, int code) {
        int[] out = new int[positions.length];
        int k = 0;
        for (int p : positions) if (col[p] == code) out[k++] = p;
        return Arrays.copyOf(out, k);
    }

    // Late materialisation: two cheap integer scans, then read amount only for the survivors.
    static long sumLate(Events e, int country, int type) {
        long s = 0;
        for (int p : refine(e.type, select(e.country, country), type)) s += e.amount[p];
        return s;
    }

    public static void main(String[] args) {
        Events e = new Events(10_000_000);
        int n = e.n;
        List<Event> objects = new ArrayList<>(n);
        for (int i = 0; i < n; i++)
            objects.add(new Event(e.ts[i], e.user[i], Events.COUNTRIES.get(e.country[i]), Events.TYPES.get(e.type[i]), e.amount[i]));
        List<Event> shuffled = new ArrayList<>(objects);
        Collections.shuffle(shuffled, new Random(1));                  // same objects, scattered order
        long[] rows = new long[n * 5];                                  // row-major: ts, user, country, type, amount
        for (int i = 0; i < n; i++) {
            rows[5 * i] = e.ts[i]; rows[5 * i + 1] = e.user[i]; rows[5 * i + 2] = e.country[i];
            rows[5 * i + 3] = e.type[i]; rows[5 * i + 4] = e.amount[i];
        }

        System.out.printf(Locale.ROOT, "SUM(amount) over %,d events%n", n);
        report("objects, allocation order", () -> { long s = 0; for (Event ev : objects) s += ev.amount(); return s; });
        report("objects, shuffled order", () -> { long s = 0; for (Event ev : shuffled) s += ev.amount(); return s; });
        report("row-major long[] (stride 5)", () -> { long s = 0; for (int i = 4; i < rows.length; i += 5) s += rows[i]; return s; });
        report("column long[]", () -> { long s = 0; for (long a : e.amount) s += a; return s; });
        System.out.printf(Locale.ROOT, "bytes scanned: row-major %,d MB, column %,d MB%n", rows.length * 8L / 1_000_000, n * 8L / 1_000_000);

        int nz = Events.COUNTRIES.indexOf("NZ"), purchase = Events.TYPES.indexOf("purchase");
        System.out.println("SUM(amount) WHERE country = 'NZ' AND type = 'purchase'");
        report("early: build each row, then filter", () -> {
            long s = 0;
            for (int i = 0; i < n; i++) {
                Event ev = new Event(e.ts[i], e.user[i], Events.COUNTRIES.get(e.country[i]), Events.TYPES.get(e.type[i]), e.amount[i]);
                if (ev.country().equals("NZ") && ev.type().equals("purchase")) s += ev.amount();
            }
            return s;
        });
        report("late: filter columns, then fetch", () -> sumLate(e, nz, purchase));
        int[] sel = select(e.country, nz);
        System.out.printf(Locale.ROOT, "selection vectors: %,d rows have NZ, %,d of those are purchases%n", sel.length, refine(e.type, sel, purchase).length);
    }
}
