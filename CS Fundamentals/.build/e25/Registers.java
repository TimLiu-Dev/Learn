import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;

// One field, two phones, concurrent writes: last-writer-wins and multi-value registers.
public class Registers {
    /** A timestamp made unique and totally ordered by breaking ties with the replica's name. */
    record Stamp(long time, String replica) implements Comparable<Stamp> {
        public int compareTo(Stamp o) {
            return Comparator.comparingLong(Stamp::time).thenComparing(Stamp::replica).compare(this, o);
        }
    }

    record Lww<T>(T value, Stamp stamp) {
        Lww<T> merge(Lww<T> o) { return o.stamp.compareTo(stamp) > 0 ? o : this; }
        Lww<T> mergeNoTieBreak(Lww<T> o) { return o.stamp.time() > stamp.time() ? o : this; }   // ties keep whatever is local
    }

    record Versioned(String value, Map<String, Integer> vv) {
        @Override public String toString() { return "(" + value + ", " + vv + ")"; }
    }

    /** Keeps every value that no other value's version vector dominates. */
    record MvRegister(Set<Versioned> entries) {
        MvRegister() { this(Set.of()); }
        MvRegister assign(String replica, String value) {
            Map<String, Integer> vv = new TreeMap<>();
            for (Versioned e : entries) e.vv().forEach((k, n) -> vv.merge(k, n, Math::max));
            vv.merge(replica, 1, Integer::sum);
            return new MvRegister(Set.of(new Versioned(value, vv)));
        }
        MvRegister merge(MvRegister o) {
            Set<Versioned> all = new LinkedHashSet<>(entries); all.addAll(o.entries);
            Set<Versioned> keep = new LinkedHashSet<>();
            for (Versioned v : all)
                if (all.stream().noneMatch(w -> !w.vv().equals(v.vv()) && dominates(w.vv(), v.vv()))) keep.add(v);
            return new MvRegister(keep);
        }
        List<String> values() { return entries.stream().map(Versioned::value).sorted().toList(); }
        private static boolean dominates(Map<String, Integer> w, Map<String, Integer> v) {
            Set<String> keys = new TreeSet<>(w.keySet()); keys.addAll(v.keySet());
            return keys.stream().allMatch(k -> w.getOrDefault(k, 0) >= v.getOrDefault(k, 0));
        }
    }

    public static void main(String[] args) {
        System.out.println("== Phone clocks: B runs 5 minutes slow. A renames the list at 10:00, B at 10:01 (real time)");
        var a = new Lww<>("Groceries", new Stamp(36_000_000, "A"));             // 10:00:00 in ms since midnight
        var b = new Lww<>("Weekend shop", new Stamp(36_060_000 - 300_000, "B")); // 10:01 real, but B's clock says 9:56
        System.out.println("merged on both phones: '" + a.merge(b).value() + "' and '" + b.merge(a).value() + "'  (the later edit is lost)");

        System.out.println("== Equal timestamps (two edits in the same millisecond, or two Lamport clocks at 7)");
        var x = new Lww<>("2 L", new Stamp(7, "A"));
        var y = new Lww<>("1 L", new Stamp(7, "B"));
        System.out.println("no tie-break:   A keeps '" + x.mergeNoTieBreak(y).value() + "', B keeps '" + y.mergeNoTieBreak(x).value() + "'  (diverged)");
        System.out.println("with tie-break: A keeps '" + x.merge(y).value() + "', B keeps '" + y.merge(x).value() + "'");

        System.out.println("== Multi-value register with version vectors");
        MvRegister start = new MvRegister().assign("A", "milk");
        MvRegister onA = start.assign("A", "2 L milk");                // both edit offline, concurrently
        MvRegister onB = start.assign("B", "oat milk");
        MvRegister merged = onA.merge(onB);
        System.out.println("A: " + onA.entries() + "  B: " + onB.entries());
        System.out.println("merged: " + merged.values() + "  (concurrent: both kept, the app asks the user)");
        MvRegister resolved = merged.assign("A", "2 L oat milk");
        System.out.println("A resolves: " + resolved.entries() + "; merged with B's old state: " + resolved.merge(onB).values());
    }
}
