import java.util.Arrays;
import java.util.concurrent.atomic.AtomicLongFieldUpdater;
import jdk.internal.vm.annotation.Contended;

public class Padded {
    static class Plain { volatile long a; volatile long b; }
    static class Isolated { volatile long a; @Contended volatile long b; }   // ask the JVM to pad b onto its own line

    static final AtomicLongFieldUpdater<Plain> PA = AtomicLongFieldUpdater.newUpdater(Plain.class, "a");
    static final AtomicLongFieldUpdater<Plain> PB = AtomicLongFieldUpdater.newUpdater(Plain.class, "b");
    static final AtomicLongFieldUpdater<Isolated> IA = AtomicLongFieldUpdater.newUpdater(Isolated.class, "a");
    static final AtomicLongFieldUpdater<Isolated> IB = AtomicLongFieldUpdater.newUpdater(Isolated.class, "b");

    static long millis(Runnable x, Runnable y) throws InterruptedException {
        Thread a = new Thread(() -> { for (int i = 0; i < 50_000_000; i++) x.run(); });
        Thread b = new Thread(() -> { for (int i = 0; i < 50_000_000; i++) y.run(); });
        long start = System.nanoTime();
        a.start(); b.start(); a.join(); b.join();
        return (System.nanoTime() - start) / 1_000_000;
    }

    static long median(Runnable x, Runnable y) throws InterruptedException {
        long[] runs = new long[9];
        for (int r = 0; r < runs.length; r++) runs[r] = millis(x, y);
        Arrays.sort(runs);
        return runs[4];
    }

    public static void main(String[] args) throws InterruptedException {
        Plain p = new Plain();
        Isolated s = new Isolated();
        millis(() -> PA.incrementAndGet(p), () -> PB.incrementAndGet(p));      // warm-up
        millis(() -> IA.incrementAndGet(s), () -> IB.incrementAndGet(s));
        System.out.println("plain fields:      median " + median(() -> PA.incrementAndGet(p), () -> PB.incrementAndGet(p)) + " ms");
        System.out.println("@Contended field:  median " + median(() -> IA.incrementAndGet(s), () -> IB.incrementAndGet(s)) + " ms");
    }
}
