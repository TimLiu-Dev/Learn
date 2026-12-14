import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;

public class Practice {
    // p: each replica's increments; n: each replica's decrements. Both only ever grow.
    record PNCounter(Map<String, Long> p, Map<String, Long> n) {
        PNCounter() { this(Map.of(), Map.of()); }
        PNCounter increment(String replica) { throw new UnsupportedOperationException("TODO: raise this replica's entry in p by 1"); }
        PNCounter decrement(String replica) { throw new UnsupportedOperationException("TODO: raise this replica's entry in n by 1"); }
        long value() { throw new UnsupportedOperationException("TODO: sum of p minus sum of n"); }
        PNCounter merge(PNCounter o) { throw new UnsupportedOperationException("TODO: entry-wise max of p, and of n"); }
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
