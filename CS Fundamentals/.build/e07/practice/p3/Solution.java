import java.util.Objects;
import java.util.concurrent.atomic.AtomicLongArray;

public class Practice {
    static final int PAD = 16;   // 16 longs = 128 bytes: one cache line on Apple silicon, two on most x86 chips

    static final class StripedCounter {
        private final int stripes;
        private final AtomicLongArray cells;
        StripedCounter(int stripes) { this.stripes = stripes; this.cells = new AtomicLongArray(stripes * PAD); }

        // Pick a stripe from the hint (any int, even negative), then spread stripes PAD slots apart.
        int cellIndex(int hint) { return Math.floorMod(hint, stripes) * PAD; }   // floorMod: never negative (L48)
        void increment(int hint) { cells.incrementAndGet(cellIndex(hint)); }
        long sum() {
            long total = 0;
            for (int s = 0; s < stripes; s++) total += cells.get(s * PAD);
            return total;
        }
    }

    // CHECKS
    public static void main(String[] args) {
        check("a new counter sums to zero", 0L, () -> new StripedCounter(4).sum());
        check("stripes sit PAD slots apart", "0 16 32 48 0", () -> {
            StripedCounter c = new StripedCounter(4);
            return c.cellIndex(0) + " " + c.cellIndex(1) + " " + c.cellIndex(2) + " " + c.cellIndex(3) + " " + c.cellIndex(4);
        });
        check("a negative hint still picks a valid cell", "16 1", () -> {
            StripedCounter c = new StripedCounter(4);
            int i = c.cellIndex(-7);
            c.increment(-7);
            return i + " " + c.sum();
        });
        check("two threads with different hints add up exactly", 100_000L, () -> {
            StripedCounter c = new StripedCounter(8);
            Thread a = new Thread(() -> { for (int i = 0; i < 50_000; i++) c.increment(-5); });
            Thread b = new Thread(() -> { for (int i = 0; i < 50_000; i++) c.increment(26); });
            a.start(); b.start(); a.join(); b.join();
            return c.sum();
        });
    }

    interface Check { Object get() throws Exception; }

    static void check(String name, Object expected, Check actual) {
        try {
            Object got = actual.get();
            System.out.println(Objects.equals(expected, got) ? "PASS " + name : "FAIL " + name + ": expected <" + expected + "> but was <" + got + ">");
        } catch (Exception e) {
            System.out.println("FAIL " + name + ": threw " + e);
        }
    }
    // END CHECKS
}
