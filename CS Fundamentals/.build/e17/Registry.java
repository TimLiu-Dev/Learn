import java.util.*;
import java.util.function.LongSupplier;
import java.util.stream.*;

// Service discovery: instances register and heartbeat; the registry forgets anyone silent for longer than the TTL.
// Liveness (still heartbeating?) and readiness (send me traffic?) are separate questions.
public class Registry {
    private static class Entry {
        final String address; long lastBeat; boolean ready;
        Entry(String address, long lastBeat) { this.address = address; this.lastBeat = lastBeat; }
    }
    private final long ttlMs;
    private final LongSupplier clock;
    private final SortedMap<String, Entry> entries = new TreeMap<>();

    Registry(long ttlMs, LongSupplier clock) { this.ttlMs = ttlMs; this.clock = clock; }

    void register(String id, String address) { entries.put(id, new Entry(address, clock.getAsLong())); }
    void heartbeat(String id, boolean ready) {
        Entry e = entries.get(id);
        if (e != null) { e.lastBeat = clock.getAsLong(); e.ready = ready; }
    }
    void deregister(String id) { entries.remove(id); }

    List<String> lookup() {
        long now = clock.getAsLong();
        List<String> expired = entries.entrySet().stream()
            .filter(e -> now - e.getValue().lastBeat > ttlMs).map(Map.Entry::getKey).toList();
        for (String id : expired)
            System.out.println("        evict " + id + ": silent for " + (now - entries.get(id).lastBeat) / 1000.0 + " s");
        expired.forEach(entries::remove);
        return entries.values().stream().filter(e -> e.ready).map(e -> e.address).toList();
    }

    static class RoundRobin {
        private final Registry registry;
        private int next = 0;
        RoundRobin(Registry registry) { this.registry = registry; }
        String pick() {
            List<String> live = registry.lookup();
            return live.isEmpty() ? null : live.get(next++ % live.size());
        }
    }

    static long now = 0;                               // a fake clock (L11): the test controls time

    static void at(Registry registry, double seconds, String what, Runnable action) {
        now = (long) (seconds * 1000); action.run();
        System.out.printf("t=%.1f  %-34s lookup %s%n", seconds, what, registry.lookup());
    }

    public static void main(String[] args) {
        Registry registry = new Registry(3000, () -> now);
        RoundRobin lb = new RoundRobin(registry);
        List<String> ids = List.of("a", "b", "c");
        at(registry, 0.0, "a, b, c register (warming up)", () -> ids.forEach(id -> registry.register(id, id + ":8080")));
        at(registry, 1.0, "all three heartbeat, ready", () -> ids.forEach(id -> registry.heartbeat(id, true)));
        System.out.println("        round robin: " + Stream.generate(lb::pick).limit(4).toList());
        at(registry, 2.0, "b heartbeats NOT ready (draining)", () -> { registry.heartbeat("a", true); registry.heartbeat("b", false); });
        at(registry, 3.0, "a, b heartbeat; c is silent", () -> { registry.heartbeat("a", true); registry.heartbeat("b", false); });
        at(registry, 4.5, "a, b heartbeat; c still silent", () -> { registry.heartbeat("a", true); registry.heartbeat("b", false); });
        at(registry, 5.0, "b deregisters on shutdown", () -> registry.deregister("b"));
        System.out.println("        round robin: " + Stream.generate(lb::pick).limit(3).toList());
    }
}
