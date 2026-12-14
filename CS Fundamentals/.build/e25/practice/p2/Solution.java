import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;

public class Practice {
    static class OrSet {
        private final String replica;
        private int counter = 0;
        final Map<String, Set<String>> adds = new TreeMap<>();   // element -> its tags
        final Set<String> tombstones = new TreeSet<>();           // removed tags
        OrSet(String replica) { this.replica = replica; }

        void add(String e) { adds.computeIfAbsent(e, k -> new TreeSet<>()).add(replica + ":" + (++counter)); }
        void remove(String e) { tombstones.addAll(adds.getOrDefault(e, Set.of())); }
        boolean contains(String e) { return adds.getOrDefault(e, Set.of()).stream().anyMatch(t -> !tombstones.contains(t)); }
        void merge(OrSet o) {
            o.adds.forEach((e, tags) -> adds.computeIfAbsent(e, k -> new TreeSet<>()).addAll(tags));
            tombstones.addAll(o.tombstones);
        }
    }

    // CHECKS
    static OrSet[] synced(String... items) {
        OrSet a = new OrSet("A");
        for (String i : items) a.add(i);
        OrSet b = new OrSet("B");
        b.merge(a);
        return new OrSet[] {a, b};
    }

    public static void main(String[] args) {
        check("add, remove and add again on one phone", List.of(true, false, true), () -> {
            OrSet a = new OrSet("A");
            a.add("milk"); boolean x = a.contains("milk");
            a.remove("milk"); boolean y = a.contains("milk");
            a.add("milk");
            return List.of(x, y, a.contains("milk"));
        });
        check("a remove on one phone reaches the other", List.of(false, false), () -> {
            OrSet[] s = synced("eggs");
            s[0].remove("eggs"); s[1].merge(s[0]); boolean b = s[1].contains("eggs");
            s[0].merge(s[1]);
            return List.of(b, s[0].contains("eggs"));
        });
        check("concurrent add and remove - the add wins on both phones", List.of(true, true), () -> {
            OrSet[] s = synced("milk");
            s[0].remove("milk"); s[1].add("milk");
            s[0].merge(s[1]); s[1].merge(s[0]);
            return List.of(s[0].contains("milk"), s[1].contains("milk"));
        });
        check("tags are unique per replica", Set.of("A:1", "A:2"), () -> {
            OrSet a = new OrSet("A"); a.add("tea"); a.add("tea");
            return a.adds.get("tea");
        });
        check("merging twice changes nothing", true, () -> {
            OrSet[] s = synced("milk", "tea");
            s[1].remove("tea"); s[0].merge(s[1]);
            String once = s[0].adds + " " + s[0].tombstones;
            s[0].merge(s[1]);
            return once.equals(s[0].adds + " " + s[0].tombstones);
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
