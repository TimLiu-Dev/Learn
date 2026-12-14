package raft;

import java.util.Comparator;
import java.util.HashSet;
import java.util.PriorityQueue;
import java.util.Random;
import java.util.Set;

/** How badly the network behaves. Every message gets its own random delay, so messages also arrive out of order. */
record Faults(double loss, double duplicate, int minDelay, int maxDelay) {
    static Faults reliable() { return new Faults(0, 0, 2, 10); }
}

/** Virtual time, an event queue and an unreliable network. One seed replays one history exactly. */
public class World {
    final Random rnd;
    Faults faults;
    private long now = 0;
    private long seq = 0;
    private record Ev(long at, long seq, Runnable action) { }
    private final PriorityQueue<Ev> queue =
        new PriorityQueue<>(Comparator.comparingLong(Ev::at).thenComparingLong(Ev::seq));
    private final Set<Long> cut = new HashSet<>();        // a link from -> to, packed into one long
    int sent = 0, lost = 0, duplicated = 0;

    World(long seed, Faults faults) { this.rnd = new Random(seed); this.faults = faults; }

    long now() { return now; }

    void schedule(long delayMs, Runnable action) { queue.add(new Ev(now + delayMs, seq++, action)); }

    void runUntil(long timeMs) {
        while (!queue.isEmpty() && queue.peek().at() <= timeMs) {
            Ev ev = queue.poll();
            now = ev.at();
            ev.action().run();
        }
        now = timeMs;
    }

    private static long link(int from, int to) { return ((long) from << 32) | to; }

    boolean linkUp(int from, int to) { return !cut.contains(link(from, to)); }

    /** Send one message: it may be cut by a partition, lost, duplicated, and is delayed at random. */
    void send(int from, int to, Runnable deliver) {
        sent++;
        if (!linkUp(from, to)) return;
        if (rnd.nextDouble() < faults.loss()) { lost++; return; }
        int copies = 1;
        if (rnd.nextDouble() < faults.duplicate()) { duplicated++; copies = 2; }
        for (int k = 0; k < copies; k++) {
            int delay = faults.minDelay() + rnd.nextInt(faults.maxDelay() - faults.minDelay() + 1);
            schedule(delay, () -> { if (linkUp(from, to)) deliver.run(); });
        }
    }

    /** Cut every link between side and the other servers 0..n-1. Clients (addresses >= n) stay connected. */
    void partition(Set<Integer> side, int n) {
        for (int a = 0; a < n; a++)
            for (int b = 0; b < n; b++)
                if (side.contains(a) != side.contains(b)) cut.add(link(a, b));
    }

    void heal() { cut.clear(); }
}
