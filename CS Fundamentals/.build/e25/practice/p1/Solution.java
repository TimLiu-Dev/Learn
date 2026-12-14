import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;

public class Practice {
    // p: each replica's increments; n: each replica's decrements. Both only ever grow.
    record PNCounter(Map<String, Long> p, Map<String, Long> n) {
        PNCounter() { this(Map.of(), Map.of()); }
        PNCounter increment(String replica) { return new PNCounter(plusOne(p, replica), n); }
        PNCounter decrement(String replica) { return new PNCounter(p, plusOne(n, replica)); }
        long value() { return sum(p) - sum(n); }
        PNCounter merge(PNCounter o) { return new PNCounter(maxMerge(p, o.p), maxMerge(n, o.n)); }

        private static Map<String, Long> plusOne(Map<String, Long> m, String replica) {
            Map<String, Long> out = new TreeMap<>(m);
            out.merge(replica, 1L, Long::sum);
            return out;
        }
        private static long sum(Map<String, Long> m) { return m.values().stream().mapToLong(Long::longValue).sum(); }
        private static Map<String, Long> maxMerge(Map<String, Long> a, Map<String, Long> b) {
            Map<String, Long> out = new TreeMap<>(a);
            b.forEach((k, v) -> out.merge(k, v, Math::max));
            return out;
        }
    }

    // CHECKS
    public static void main(String[] args) {
        PNCounter start = new PNCounter();
        check("increments and decrements on one phone", 1L, () -> start.increment("A").increment("A").decrement("A").value());
        check("two phones each change the counter offline, then merge", List.of(1L, true), () -> {
            PNCounter a = start.increment("A").increment("A"), b = start.decrement("B");
            return List.of(a.merge(b).value(), a.merge(b).equals(b.merge(a)));
        });
        check("merging the same state twice changes nothing", true, () -> {
            PNCounter a = start.increment("A").decrement("B");
            return a.merge(a).equals(a);
        });
        check("a decrement survives merging with an older copy", 1L, () -> {
            PNCounter synced = start.increment("A").increment("A");
            return synced.decrement("A").merge(synced).value();
        });
        check("merge is associative over three phones", List.of(true, -1L), () -> {
            PNCounter a = start.increment("A"), b = start.increment("B").decrement("B"), c = start.decrement("C").decrement("C");
            return List.of(a.merge(b).merge(c).equals(a.merge(b.merge(c))), a.merge(b).merge(c).value());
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
