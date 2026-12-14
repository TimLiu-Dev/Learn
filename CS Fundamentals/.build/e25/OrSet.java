import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;

// Adding and removing items on two offline phones: a plain set, a 2P-Set and an add-wins OR-Set.
public class OrSet {
    private final String replica;
    private int counter = 0;
    final Map<String, Set<String>> adds = new TreeMap<>();   // element -> every tag ever added for it
    final Set<String> tombstones = new TreeSet<>();           // tags that some remove has seen

    /** State-based observed-remove set: every add gets a unique tag; a remove tombstones the tags it has seen. */
    OrSet(String replica) { this.replica = replica; }

    void add(String e) { adds.computeIfAbsent(e, k -> new TreeSet<>()).add(replica + ":" + (++counter)); }
    void remove(String e) { tombstones.addAll(adds.getOrDefault(e, Set.of())); }   // only the tags observed here
    boolean contains(String e) { return adds.getOrDefault(e, Set.of()).stream().anyMatch(t -> !tombstones.contains(t)); }
    List<String> elements() { return adds.keySet().stream().filter(this::contains).toList(); }
    void merge(OrSet o) {
        o.adds.forEach((e, tags) -> adds.computeIfAbsent(e, k -> new TreeSet<>()).addAll(tags));
        tombstones.addAll(o.tombstones);
    }
    OrSet copyAs(String name) { OrSet s = new OrSet(name); s.merge(this); return s; }

    /** Two-phase set: an added set and a removed set of values. Once removed, gone for good. */
    static class TwoPSet {
        final Set<String> added = new TreeSet<>(), removed = new TreeSet<>();
        List<String> elements() { return added.stream().filter(e -> !removed.contains(e)).toList(); }
        void merge(TwoPSet o) { added.addAll(o.added); removed.addAll(o.removed); }
    }

    public static void main(String[] args) {
        System.out.println("== A plain set merged by union: A removes eggs, B still has them");
        Set<String> pa = new TreeSet<>(List.of("eggs", "milk")), pb = new TreeSet<>(List.of("eggs", "milk"));
        pa.remove("eggs");
        pa.addAll(pb);
        System.out.println("A after syncing with B: " + pa + "  (the removed eggs came back)");

        System.out.println("== 2P-Set: A removes milk, then the user adds milk again");
        TwoPSet t = new TwoPSet();
        t.added.addAll(List.of("eggs", "milk")); t.removed.add("milk"); t.added.add("milk");
        System.out.println("elements: " + t.elements() + "  (a removed value can never return)");

        System.out.println("== OR-Set: start in sync, then A removes milk while B adds milk again, offline");
        OrSet a = new OrSet("A"); a.add("eggs"); a.add("milk");
        OrSet b = a.copyAs("B");
        a.remove("milk");
        b.add("milk");
        System.out.println("A sees " + a.elements() + ", B sees " + b.elements());
        a.merge(b); b.merge(a);
        System.out.println("after sync both see " + a.elements() + " and " + b.elements());
        System.out.println("milk's tags: " + a.adds.get("milk") + ", tombstones: " + a.tombstones + "  (B's new tag was never observed by A's remove)");

        System.out.println("== The price: tombstones");
        OrSet c = new OrSet("C");
        for (int i = 0; i < 10_000; i++) { c.add("milk"); c.remove("milk"); }
        c.add("bread");
        System.out.println("visible: " + c.elements() + "; tags stored: " + c.adds.values().stream().mapToInt(Set::size).sum() + "; tombstones: " + c.tombstones.size());
    }
}
