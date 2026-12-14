import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.LongAdder;

public class Adder {
    static final int PER_THREAD = 5_000_000;

    // Runs `threads` threads that each call inc PER_THREAD times; returns elapsed ms.
    static long millis(int threads, Runnable inc) throws InterruptedException {
        List<Thread> ts = new ArrayList<>();
        for (int t = 0; t < threads; t++) ts.add(new Thread(() -> { for (int i = 0; i < PER_THREAD; i++) inc.run(); }));
        long start = System.nanoTime();
        for (Thread t : ts) t.start();
        for (Thread t : ts) t.join();
        return (System.nanoTime() - start) / 1_000_000;
    }

    static long median(int threads, Runnable inc) throws InterruptedException {
        long[] runs = new long[5];
        for (int r = 0; r < runs.length; r++) runs[r] = millis(threads, inc);
        Arrays.sort(runs);
        return runs[2];
    }

    public static void main(String[] args) throws InterruptedException {
        AtomicLong atomic = new AtomicLong();
        LongAdder adder = new LongAdder();
        millis(4, atomic::incrementAndGet); millis(4, adder::increment);     // warm-up
        System.out.println("threads  AtomicLong  LongAdder   (median ms for threads x 5M increments)");
        for (int threads : new int[] {1, 2, 4, 8, 16}) {
            System.out.printf("%7d  %10d  %9d%n", threads, median(threads, atomic::incrementAndGet), median(threads, adder::increment));
        }
        System.out.println("sums agree with the work done: " + (atomic.get() == adder.sum()));
    }
}
