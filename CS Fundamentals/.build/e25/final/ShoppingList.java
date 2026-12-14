import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.Random;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.function.Consumer;

// A shared shopping list for two phones and a server: an add-wins OR-Set of items, plus a last-writer-wins
// quantity and "done" flag per item, stamped with Lamport clocks. Then a randomized convergence test.
public class ShoppingList {
    record Stamp(long time, String replica) implements Comparable<Stamp> {
        public int compareTo(Stamp o) { return Comparator.comparingLong(Stamp::time).thenComparing(Stamp::replica).compare(this, o); }
    }

    record Lww<T>(T value, Stamp stamp) { }

    final String replica;
    private final boolean tieBreak;
    private long clock = 0;                                        // Lamport clock: max on merge, +1 per write
    private int tags = 0;
    private final Map<String, Set<String>> adds = new TreeMap<>();
    private final Set<String> tombstones = new TreeSet<>();
    private final Map<String, Lww<Integer>> qty = new TreeMap<>();
    private final Map<String, Lww<Boolean>> done = new TreeMap<>();

    ShoppingList(String replica, boolean tieBreak) { this.replica = replica; this.tieBreak = tieBreak; }
    ShoppingList(String replica) { this(replica, true); }

    private Stamp stamp() { return new Stamp(++clock, replica); }
    private <T> Lww<T> pick(Lww<T> a, Lww<T> b) {
        if (tieBreak) return b.stamp().compareTo(a.stamp()) > 0 ? b : a;
        return b.stamp().time() > a.stamp().time() ? b : a;
    }

    boolean contains(String item) { return adds.getOrDefault(item, Set.of()).stream().anyMatch(t -> !tombstones.contains(t)); }
    void add(String item, int n) {
        adds.computeIfAbsent(item, k -> new TreeSet<>()).add(replica + ":" + (++tags));
        qty.put(item, new Lww<>(n, stamp())); done.put(item, new Lww<>(false, stamp()));
    }
    void remove(String item) { tombstones.addAll(adds.getOrDefault(item, Set.of())); }
    void setQty(String item, int n) { if (contains(item)) qty.put(item, new Lww<>(n, stamp())); }
    void check(String item) { if (contains(item)) done.put(item, new Lww<>(true, stamp())); }

    void merge(ShoppingList o) {
        clock = Math.max(clock, o.clock);
        o.adds.forEach((e, t) -> adds.computeIfAbsent(e, k -> new TreeSet<>()).addAll(t));
        tombstones.addAll(o.tombstones);
        o.qty.forEach((k, v) -> qty.merge(k, v, this::pick));
        o.done.forEach((k, v) -> done.merge(k, v, this::pick));
    }
    ShoppingList copy() { ShoppingList c = new ShoppingList(replica, tieBreak); c.merge(this); c.clock = clock; c.tags = tags; return c; }
    List<String> view() {
        return adds.keySet().stream().filter(this::contains)
            .map(it -> it + " x" + qty.get(it).value() + (done.get(it).value() ? " done" : "")).toList();
    }

    private record Msg(int at, int seq, int to, int from, ShoppingList state) { }

    /** Phones A (0) and B (1) sync only with the server (2), over a channel that delays, loses and duplicates. */
    static boolean converges(long seed, boolean tieBreak) {
        Random rnd = new Random(seed);
        List<ShoppingList> r = List.of(new ShoppingList("A", tieBreak), new ShoppingList("B", tieBreak), new ShoppingList("S", tieBreak));
        boolean[] online = {true, true};
        PriorityQueue<Msg> q = new PriorityQueue<>(Comparator.comparingInt(Msg::at).thenComparingInt(Msg::seq));
        int[] seq = {0};
        interface Sender { void send(int now, int from, int to); }
        Sender send = (now, from, to) -> {
            if (rnd.nextDouble() < 0.2) return;                                 // lost
            int copies = rnd.nextDouble() < 0.2 ? 2 : 1;
            for (int k = 0; k < copies; k++) q.add(new Msg(now + 1 + rnd.nextInt(50), seq[0]++, to, from, r.get(from).copy()));
        };
        List<String> items = List.of("milk", "eggs", "bread", "tea", "rice", "apples");
        for (int now = 0; now < 4_000; now++) {
            while (!q.isEmpty() && q.peek().at() <= now) {
                Msg m = q.poll();
                if (m.to() < 2 && !online[m.to()]) continue;                    // a phone that is offline hears nothing
                r.get(m.to()).merge(m.state());
                if (m.to() == 2) send.send(now, 2, m.from());                   // the server answers with its state
            }
            for (int p = 0; p <= 1; p++) {
                if (now < 2_000 && rnd.nextInt(100) == 0) online[p] = !online[p];
                if (now >= 2_000) online[p] = true;
                if (now < 2_000 && rnd.nextInt(15) == 0) {
                    String item = items.get(rnd.nextInt(items.size()));
                    switch (rnd.nextInt(4)) {
                        case 0 -> r.get(p).add(item, 1 + rnd.nextInt(3));
                        case 1 -> r.get(p).remove(item);
                        case 2 -> r.get(p).setQty(item, 1 + rnd.nextInt(5));
                        default -> r.get(p).check(item);
                    }
                }
                if (online[p] && now % 25 == p) send.send(now, p, 2);
            }
        }
        return r.get(0).view().equals(r.get(2).view()) && r.get(1).view().equals(r.get(2).view());
    }

    static void scenario(String title, Consumer<ShoppingList> setup, Consumer<ShoppingList> onA, Consumer<ShoppingList> onB) {
        ShoppingList s = new ShoppingList("S"), a = new ShoppingList("A"), b = new ShoppingList("B");
        setup.accept(a); s.merge(a); b.merge(s);
        onA.accept(a); onB.accept(b);
        s.merge(a); s.merge(b); a.merge(s); b.merge(s);
        System.out.println(String.format("%-44s A %s | B %s | S %s", title, a.view(), b.view(), s.view()));
    }

    public static void main(String[] args) {
        System.out.println("== Scenarios (A and B start in sync, edit offline, then sync through the server)");
        scenario("A removes milk, B changes its quantity", l -> l.add("milk", 1), l -> l.remove("milk"), l -> l.setQty("milk", 3));
        scenario("A removes milk, B adds milk again", l -> l.add("milk", 1), l -> l.remove("milk"), l -> l.add("milk", 2));
        scenario("both set the eggs quantity at clock 3", l -> l.add("eggs", 1), l -> l.setQty("eggs", 6), l -> l.setQty("eggs", 12));
        scenario("A ticks bread off, B changes its quantity", l -> l.add("bread", 1), l -> l.check("bread"), l -> l.setQty("bread", 2));

        System.out.println("== Randomized: 2,000 ticks of offline edits, flaky connectivity, 20% loss, 20% dup; then everyone online");
        for (boolean tieBreak : List.of(true, false)) {
            List<Long> bad = new ArrayList<>();
            for (long seed = 1; seed <= 500; seed++) if (!converges(seed, tieBreak)) bad.add(seed);
            System.out.println(String.format("%-30s converged in %d of 500 seeds%s", tieBreak ? "LWW with replica tie-break" : "LWW without tie-break",
                500 - bad.size(), bad.isEmpty() ? "" : "; first failure: seed " + bad.get(0)));
        }
    }
}
