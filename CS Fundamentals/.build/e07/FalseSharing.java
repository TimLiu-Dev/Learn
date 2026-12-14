import java.util.Arrays;
import java.util.concurrent.atomic.AtomicLongArray;

public class FalseSharing {
    // Two threads, each incrementing ONLY its own slot. No data is shared; only (maybe) a cache line.
    static long millis(int gap) throws InterruptedException {
        AtomicLongArray slots = new AtomicLongArray(64);
        Thread a = new Thread(() -> { for (int i = 0; i < 50_000_000; i++) slots.incrementAndGet(0); });
        Thread b = new Thread(() -> { for (int i = 0; i < 50_000_000; i++) slots.incrementAndGet(gap); });
        long start = System.nanoTime();
        a.start(); b.start(); a.join(); b.join();
        return (System.nanoTime() - start) / 1_000_000;
    }

    public static void main(String[] args) throws InterruptedException {
        millis(1); millis(32);                                   // warm-up: let the JIT compile the loops
        for (int gap : new int[] {1, 32}) {
            long[] runs = new long[9];
            for (int r = 0; r < runs.length; r++) runs[r] = millis(gap);
            Arrays.sort(runs);
            System.out.printf("slots 0 and %-2d (%3d bytes apart): best %4d ms, median %4d ms, worst %4d ms%n",
                gap, gap * 8, runs[0], runs[4], runs[8]);
        }
    }
}
