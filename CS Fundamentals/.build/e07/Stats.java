import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import java.util.concurrent.atomic.LongAdder;

public class Stats {
    // Immutable snapshot: one CAS swaps the whole thing, so count and max can never disagree.
    record Snapshot(long count, long max) {}

    static final AtomicReference<Snapshot> stats = new AtomicReference<>(new Snapshot(0, Long.MIN_VALUE));
    static final LongAdder attempts = new LongAdder();   // how often the update function ran
    static final LongAdder retries = new LongAdder();    // how often our own CAS lost

    // The CAS loop written out: read, compute a new immutable value, try to swap, retry if someone beat us.
    static void recordByHand(long x) {
        while (true) {
            Snapshot old = stats.get();
            Snapshot next = new Snapshot(old.count() + 1, Math.max(old.max(), x));
            if (stats.compareAndSet(old, next)) return;
            retries.increment();
        }
    }

    // The same loop, packaged: updateAndGet may run the lambda more than once.
    static void record(long x) {
        stats.updateAndGet(old -> {
            attempts.increment();
            return new Snapshot(old.count() + 1, Math.max(old.max(), x));
        });
    }

    public static void main(String[] args) throws InterruptedException {
        List<Thread> workers = new ArrayList<>();
        for (int t = 0; t < 4; t++) {
            final int id = t;
            Thread w = new Thread(() -> {
                for (int i = 0; i < 250_000; i++) {
                    long x = (i * 31L + id * 7L) % 1_000_003;
                    if (i % 2 == 0) recordByHand(x); else record(x);
                }
            });
            workers.add(w);
            w.start();
        }
        for (Thread w : workers) w.join();
        System.out.println(stats.get());
        System.out.println("lambda ran " + attempts.sum() + " times for 500000 updates; hand loop retried " + retries.sum() + " times");
    }
}
