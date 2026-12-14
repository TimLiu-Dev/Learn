import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Random;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.function.BinaryOperator;
import java.util.function.Function;

// Two phones count the same thing while offline. Which merge function gives the right total?
public class Counters {
    /** Grow-only counter: one entry per replica; a replica only ever raises its own entry. */
    record GCounter(Map<String, Long> counts) {
        GCounter() { this(Map.of()); }
        GCounter increment(String replica) {
            Map<String, Long> m = new TreeMap<>(counts);
            m.merge(replica, 1L, Long::sum);
            return new GCounter(m);
        }
        long value() { return counts.values().stream().mapToLong(Long::longValue).sum(); }
        GCounter merge(GCounter o) {
            Map<String, Long> m = new TreeMap<>();
            java.util.Set<String> keys = new TreeSet<>(counts.keySet()); keys.addAll(o.counts.keySet());
            for (String k : keys) m.put(k, Math.max(counts.getOrDefault(k, 0L), o.counts.getOrDefault(k, 0L)));
            return new GCounter(m);
        }
    }

    /** Increments and decrements as two grow-only counters. */
    record PNCounter(GCounter p, GCounter n) {
        PNCounter() { this(new GCounter(), new GCounter()); }
        PNCounter increment(String replica) { return new PNCounter(p.increment(replica), n); }
        PNCounter decrement(String replica) { return new PNCounter(p, n.increment(replica)); }
        long value() { return p.value() - n.value(); }
        PNCounter merge(PNCounter o) { return new PNCounter(p.merge(o.p), n.merge(o.n)); }
    }

    /** Checks the three laws on random triples; returns "ok" or the first counterexample. */
    static <T> List<String> laws(Random rnd, Function<Random, T> gen, BinaryOperator<T> merge) {
        String comm = "ok", assoc = "ok", idem = "ok";
        for (int i = 0; i < 10_000; i++) {
            T a = gen.apply(rnd), b = gen.apply(rnd), c = gen.apply(rnd);
            if (comm.equals("ok") && !Objects.equals(merge.apply(a, b), merge.apply(b, a))) comm = "FAILS";
            if (assoc.equals("ok") && !Objects.equals(merge.apply(merge.apply(a, b), c), merge.apply(a, merge.apply(b, c)))) assoc = "FAILS";
            if (idem.equals("ok") && !Objects.equals(merge.apply(a, a), a)) idem = "FAILS: " + a + " merged with itself is " + merge.apply(a, a);
        }
        return List.of(comm, assoc, idem);
    }

    static GCounter randomG(Random rnd) {
        List<String> keep = new ArrayList<>();
        for (String r : List.of("A", "B", "C")) if (rnd.nextBoolean()) keep.add(r);
        Map<String, Long> m = new TreeMap<>();
        for (String r : keep) m.put(r, (long) rnd.nextInt(6));
        return new GCounter(m);
    }

    interface Inc<T> { T apply(T x, String replica); }

    static <T> void story(String name, T start, Inc<T> inc, BinaryOperator<T> merge, Function<T, Long> value) {
        T a = inc.apply(start, "A"), b = inc.apply(start, "B");
        T a1 = merge.apply(a, b), b1 = merge.apply(b, a);
        a = a1; b = b1;
        long once = value.apply(a);
        a = merge.apply(a, b);
        System.out.println(String.format("%-16s after sync: %d and %d; after the duplicate: %d (want 2)", name, once, value.apply(b), value.apply(a)));
    }

    public static void main(String[] args) {
        Random rnd = new Random(25);
        System.out.println("== The three laws, 10,000 random triples each");
        System.out.println(String.format("%-16s %-12s %-12s %s", "merge", "commutative", "associative", "idempotent"));
        Map<String, List<String>> rows = new java.util.LinkedHashMap<>();
        rows.put("max of one Long", laws(rnd, r -> (long) r.nextInt(10), Math::max));
        rows.put("sum of one Long", laws(rnd, r -> (long) r.nextInt(10), Long::sum));
        rows.put("G-Counter", laws(rnd, Counters::randomG, GCounter::merge));
        rows.put("PN-Counter", laws(rnd, r -> new PNCounter(randomG(r), randomG(r)), PNCounter::merge));
        for (var e : rows.entrySet())
            System.out.println(String.format("%-16s %-12s %-12s %s", e.getKey(), e.getValue().get(0), e.getValue().get(1), e.getValue().get(2)));

        System.out.println("== Two phones each add 1 offline, sync, then sync again (a duplicate message)");
        story("max of one Long", 0L, (x, r) -> x + 1, Math::max, x -> x);
        story("sum of one Long", 0L, (x, r) -> x + 1, Long::sum, x -> x);
        story("G-Counter", new GCounter(), GCounter::increment, GCounter::merge, GCounter::value);
        PNCounter pn = new PNCounter().increment("A").increment("A").merge(new PNCounter().decrement("B"));
        System.out.println("PN-Counter       A adds 2, B removes 1: " + pn.value() + ", state " + pn);
    }
}
