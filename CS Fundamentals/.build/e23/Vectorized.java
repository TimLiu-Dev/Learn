import java.util.*;
import java.util.function.LongSupplier;
import java.util.function.Predicate;

public class Vectorized {
    // Row at a time (the Volcano iterator model, as in E20): every operator hands up one row per next() call.
    record Row(int type, long amount) {}
    interface RowOp { Row next(); }

    static final class RowScan implements RowOp {
        private final Events e;
        private int i = 0;
        RowScan(Events e) { this.e = e; }
        public Row next() { return i < e.n ? new Row(e.type[i], e.amount[i++]) : null; }
    }

    static final class RowFilter implements RowOp {
        private final RowOp input;
        private final Predicate<Row> keep;
        RowFilter(RowOp input, Predicate<Row> keep) { this.input = input; this.keep = keep; }
        public Row next() {
            while (true) { Row r = input.next(); if (r == null || keep.test(r)) return r; }
        }
    }

    static long rowSum(RowOp op) {
        long s = 0;
        for (Row r = op.next(); r != null; r = op.next()) s += r.amount();
        return s;
    }

    // Batch at a time: each next() hands up 1,024 rows as plain arrays plus a selection vector of live positions.
    static final class Batch {
        final int[] type, sel;
        final long[] amount;
        int size, selected;
        Batch(int n) { type = new int[n]; amount = new long[n]; sel = new int[n]; }
    }
    interface BatchOp { Batch next(); }

    static final class BatchScan implements BatchOp {
        private final Events e;
        private final Batch batch = new Batch(1024);                    // reused: no garbage
        private int from = 0;
        BatchScan(Events e) { this.e = e; }
        public Batch next() {
            if (from >= e.n) return null;
            int n = Math.min(1024, e.n - from);
            System.arraycopy(e.type, from, batch.type, 0, n);
            System.arraycopy(e.amount, from, batch.amount, 0, n);
            batch.size = n; batch.selected = n;
            for (int i = 0; i < n; i++) batch.sel[i] = i;
            from += n;
            return batch;
        }
    }

    static final class BatchFilterEq implements BatchOp {
        private final BatchOp input;
        private final int code;
        BatchFilterEq(BatchOp input, int code) { this.input = input; this.code = code; }
        public Batch next() {
            Batch b = input.next();
            if (b == null) return null;
            int k = 0;
            for (int j = 0; j < b.selected; j++) { int i = b.sel[j]; if (b.type[i] == code) b.sel[k++] = i; }   // a tight loop over ints
            b.selected = k;
            return b;
        }
    }

    static long batchSum(BatchOp op) {
        long s = 0;
        for (Batch b = op.next(); b != null; b = op.next()) for (int j = 0; j < b.selected; j++) s += b.amount[b.sel[j]];
        return s;
    }

    static void timeAll(Map<String, LongSupplier> tasks) {
        tasks.forEach((name, task) -> {
            double best = Double.MAX_VALUE;
            long r = 0;
            for (int run = 0; run < 15; run++) {
                long t = System.nanoTime();
                r = task.getAsLong();
                best = Math.min(best, (System.nanoTime() - t) / 1e6);
            }
            System.out.printf(Locale.ROOT, "  %-30s %6.1f ms   sum %,d%n", name, best, r);
        });
    }

    public static void main(String[] args) {
        Events e = new Events(10_000_000);
        int purchase = Events.TYPES.indexOf("purchase");
        Map<String, LongSupplier> tasks = new LinkedHashMap<>();
        tasks.put("row at a time (Volcano)", () -> rowSum(new RowFilter(new RowScan(e), r -> r.type() == purchase)));
        tasks.put("batch at a time (1,024 rows)", () -> batchSum(new BatchFilterEq(new BatchScan(e), purchase)));
        tasks.put("one hand-written loop", () -> { long s = 0; for (int i = 0; i < e.n; i++) if (e.type[i] == purchase) s += e.amount[i]; return s; });
        System.out.printf(Locale.ROOT, "SUM(amount) WHERE type = 'purchase' over %,d rows%n", e.n);
        System.out.println("only this plan has ever run:");
        timeAll(tasks);

        // A real engine runs many plan shapes through the same operator classes. Run a few others,
        // so the JIT sees several filters and operator classes at the same call sites, then time again.
        int cart = Events.TYPES.indexOf("cart");
        for (int k = 0; k < 20; k++) {
            rowSum(new RowFilter(new RowFilter(new RowScan(e), r -> r.type() != 0), r -> r.amount() > 0));
            rowSum(new RowFilter(new RowScan(e), r -> r.type() == cart));
            batchSum(new BatchFilterEq(new BatchFilterEq(new BatchScan(e), cart), cart));
        }
        System.out.println("after three other plans have run:");
        timeAll(tasks);
    }
}
