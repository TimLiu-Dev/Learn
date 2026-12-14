import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.Random;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;

// Two devices edit a shared counter and set, and sync over a channel that delays, loses and duplicates messages.
// State-based: send your whole state now and then, and merge what arrives. Op-based: send each operation once.
public class Sync {
    static class Replica {
        final String name;
        final Map<String, Long> counts = new TreeMap<>();               // a G-Counter
        final Map<String, Set<String>> adds = new TreeMap<>();          // an OR-Set
        final Set<String> tombstones = new TreeSet<>();
        private int tags = 0;
        Replica(String name) { this.name = name; }

        void increment() { counts.merge(name, 1L, Long::sum); }
        String add(String e) { String t = name + ":" + (++tags); adds.computeIfAbsent(e, k -> new TreeSet<>()).add(t); return t; }
        Set<String> remove(String e) { Set<String> t = Set.copyOf(adds.getOrDefault(e, Set.of())); tombstones.addAll(t); return t; }
        void merge(Replica o) {
            o.counts.forEach((k, v) -> counts.merge(k, v, Math::max));
            o.adds.forEach((e, t) -> adds.computeIfAbsent(e, k -> new TreeSet<>()).addAll(t));
            tombstones.addAll(o.tombstones);
        }
        Replica copy() { Replica r = new Replica(name); r.merge(this); return r; }
        int size() { return counts.size() + adds.values().stream().mapToInt(Set::size).sum() + tombstones.size(); }
        String view() {
            long total = counts.values().stream().mapToLong(Long::longValue).sum();
            return total + " " + adds.keySet().stream().filter(e -> adds.get(e).stream().anyMatch(t -> !tombstones.contains(t))).toList();
        }
    }

    sealed interface Payload permits State, Inc, Add, Remove { }
    record State(Replica r) implements Payload { }
    record Inc() implements Payload { }
    record Add(String e, String tag) implements Payload { }
    record Remove(Set<String> tags) implements Payload { }

    static class Channel {
        private record Msg(int at, int seq, int to, Payload p) { }
        private final Random rnd;
        private final double loss, dup;
        private final PriorityQueue<Msg> q = new PriorityQueue<>(Comparator.comparingInt(Msg::at).thenComparingInt(Msg::seq));
        private int seq = 0;
        Channel(Random rnd, double loss, double dup) { this.rnd = rnd; this.loss = loss; this.dup = dup; }
        void send(int now, int to, Payload p) {
            if (rnd.nextDouble() < loss) return;
            int copies = rnd.nextDouble() < dup ? 2 : 1;
            for (int k = 0; k < copies; k++) q.add(new Msg(now + 1 + rnd.nextInt(100), seq++, to, p));
        }
        List<Msg> due(int now) {
            List<Msg> out = new ArrayList<>();
            while (!q.isEmpty() && q.peek().at() <= now) out.add(q.poll());
            return out;
        }
    }

    /** Returns true if both replicas end with the same view; sent collects message sizes. */
    static boolean run(long seed, boolean opBased, double loss, double dup, List<Integer> sent) {
        Random rnd = new Random(seed);
        Channel net = new Channel(rnd, loss, dup);
        List<Replica> r = List.of(new Replica("A"), new Replica("B"));
        List<String> items = List.of("milk", "eggs", "bread", "tea");
        for (int now = 0; now < 3_000; now++) {
            for (var m : net.due(now)) {
                Replica to = r.get(m.to());
                switch (m.p()) {
                    case State s -> to.merge(s.r());
                    case Inc i -> to.counts.merge(r.get(1 - m.to()).name, 1L, Long::sum);
                    case Add a -> to.adds.computeIfAbsent(a.e(), k -> new TreeSet<>()).add(a.tag());
                    case Remove rm -> to.tombstones.addAll(rm.tags());
                }
            }
            for (int i = 0; i <= 1; i++) {
                int other = 1 - i;
                if (now < 1_000 && rnd.nextInt(20) == 0) {               // a local edit, applied at once
                    String e = items.get(rnd.nextInt(items.size()));
                    Payload op = switch (rnd.nextInt(4)) {
                        case 0, 1 -> { r.get(i).increment(); yield new Inc(); }
                        case 2 -> new Add(e, r.get(i).add(e));
                        default -> new Remove(r.get(i).remove(e));
                    };
                    if (opBased) { net.send(now, other, op); sent.add(1); }
                }
                if (!opBased && now % 20 == i) {                           // anti-entropy: ship the whole state
                    net.send(now, other, new State(r.get(i).copy())); sent.add(r.get(i).size());
                }
            }
        }
        return r.get(0).view().equals(r.get(1).view());
    }

    record Setup(String label, boolean opBased, double loss, double dup) { }

    public static void main(String[] args) {
        System.out.println("1,000 seeds; 2 devices edit for 1,000 ticks, then the channel runs 2,000 more; delays 1-100 ticks");
        System.out.println(String.format("%-34s %-16s %s", "design / channel", "converged", "avg message size"));
        for (Setup s : List.of(
                new Setup("state-based, 20% loss, 20% dup", false, 0.2, 0.2),
                new Setup("op-based, 20% loss, 20% dup", true, 0.2, 0.2),
                new Setup("op-based, 0% loss, 20% dup", true, 0.0, 0.2),
                new Setup("op-based, reliable exactly-once", true, 0.0, 0.0))) {
            List<Integer> sizes = new ArrayList<>();
            int ok = 0;
            for (long seed = 1; seed <= 1_000; seed++) if (run(seed, s.opBased(), s.loss(), s.dup(), sizes)) ok++;
            System.out.println(String.format("%-34s %-16s %.1f entries", s.label(), ok + " of 1000",
                sizes.stream().mapToInt(Integer::intValue).average().orElse(0)));
        }
    }
}
