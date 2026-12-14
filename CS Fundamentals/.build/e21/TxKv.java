import java.util.*;
import java.util.function.*;
import java.util.stream.*;

// A transactional key-value store with an isolation switch, and a randomized hunt for anomalies.
public class TxKv {
    enum Level { TWO_PL, SI, SSI }

    sealed interface Res permits Ok, Wait, Aborted {}
    record Ok(int value) implements Res {}
    record Wait() implements Res {}
    record Aborted() implements Res {}
    static final Res OK = new Ok(0), WAIT = new Wait(), ABORTED = new Aborted();

    static class Tx {
        final int id; final long start;
        String state = "active"; long commitTs = Long.MAX_VALUE;
        final Set<String> reads = new HashSet<>(); final Map<String, Integer> writes = new HashMap<>();   // SI: private writes
        final Map<String, Integer> undo = new HashMap<>();                                               // 2PL: before-images
        Tx(int id, long start) { this.id = id; this.start = start; }
    }
    record Ver(int value, long ts) {}

    static class Store {
        final Level level;
        private long clock = 1;
        private final List<Tx> txs = new ArrayList<>();
        private final Map<String, List<Ver>> chains = new HashMap<>();              // SI: (value, commit ts)
        private final Map<String, Integer> data;                                     // 2PL: one version
        private final Map<String, Map<Integer, Boolean>> locks = new HashMap<>();    // key -> (tx -> exclusive?)
        private final Map<Integer, Set<Integer>> waitsFor = new HashMap<>();
        Store(Map<String, Integer> init, Level level) {
            this.level = level; data = new HashMap<>(init);
            init.forEach((k, v) -> chains.put(k, new ArrayList<>(List.of(new Ver(v, 1)))));
        }

        Tx begin() { Tx t = new Tx(txs.size() + 1, clock); txs.add(t); return t; }
        int value(String k) { if (level == Level.TWO_PL) return data.get(k); List<Ver> c = chains.get(k); return c.get(c.size() - 1).value(); }

        Res read(Tx t, String k) {
            if (t.state.equals("aborted")) return ABORTED;
            if (level == Level.TWO_PL) return lock(t, k, false) ? new Ok(data.get(k)) : blocked(t);
            t.reads.add(k);
            if (t.writes.containsKey(k)) return new Ok(t.writes.get(k));
            List<Ver> c = chains.get(k);
            for (int i = c.size() - 1; i >= 0; i--) if (c.get(i).ts() <= t.start) return new Ok(c.get(i).value());
            throw new NoSuchElementException(k);
        }

        Res write(Tx t, String k, int v) {
            if (t.state.equals("aborted")) return ABORTED;
            if (level == Level.TWO_PL) {
                if (!lock(t, k, true)) return blocked(t);
                t.undo.putIfAbsent(k, data.get(k)); data.put(k, v);
            } else t.writes.put(k, v);
            return OK;
        }

        Res commit(Tx t) {
            if (t.state.equals("aborted")) return ABORTED;
            if (level == Level.TWO_PL) { release(t); t.state = "committed"; return OK; }     // strict: locks held until now
            for (String k : t.writes.keySet()) {                                             // first committer wins
                List<Ver> c = chains.get(k);
                if (c.get(c.size() - 1).ts() > t.start) return abort(t);
            }
            if (level == Level.SSI && dangerous(t)) return abort(t);
            t.commitTs = ++clock; t.state = "committed";
            t.writes.forEach((k, v) -> chains.get(k).add(new Ver(v, t.commitTs)));
            return OK;
        }

        // ---- 2PL: shared/exclusive locks, waits-for graph, youngest victim ----
        private boolean lock(Tx t, String k, boolean exclusive) {
            Map<Integer, Boolean> holders = locks.computeIfAbsent(k, x -> new HashMap<>());
            Boolean mine = holders.get(t.id);
            if (Boolean.TRUE.equals(mine) || (mine != null && mine == exclusive)) return true;
            Set<Integer> blockers = new HashSet<>();
            holders.forEach((id, x) -> { if (id != t.id && (exclusive || x)) blockers.add(id); });
            if (!blockers.isEmpty()) { waitsFor.put(t.id, blockers); return false; }
            waitsFor.remove(t.id); holders.put(t.id, exclusive);
            return true;
        }
        private void release(Tx t) { locks.values().forEach(h -> h.remove(t.id)); waitsFor.remove(t.id); }
        private List<Integer> path(int target, int n, Set<Integer> seen) {
            for (int m : waitsFor.getOrDefault(n, Set.of())) {
                if (m == target) return List.of(n);
                if (seen.contains(m)) continue;
                Set<Integer> s2 = new HashSet<>(seen); s2.add(m);
                List<Integer> p = path(target, m, s2);
                if (p != null) { List<Integer> out = new ArrayList<>(List.of(n)); out.addAll(p); return out; }
            }
            return null;
        }
        private Res blocked(Tx t) {
            List<Integer> cycle = path(t.id, t.id, Set.of(t.id));
            if (cycle == null) return WAIT;
            Tx victim = txs.get(Collections.max(cycle) - 1);
            victim.undo.forEach(data::put);
            release(victim); victim.state = "aborted";
            return victim == t ? ABORTED : WAIT;
        }

        // ---- SSI: abort t if it would complete a dangerous structure of two rw-antidependencies ----
        private boolean concurrent(Tx a, Tx b) {
            return a != b && !a.state.equals("aborted") && !b.state.equals("aborted") && a.start < b.commitTs && b.start < a.commitTs;
        }
        private boolean rw(Tx a, Tx b) { return concurrent(a, b) && a.reads.stream().anyMatch(b.writes::containsKey); }
        private boolean dangerous(Tx t) {
            List<Tx> others = txs.stream().filter(o -> concurrent(o, t)).toList();
            if (others.stream().anyMatch(o -> rw(o, t)) && others.stream().anyMatch(o -> rw(t, o))) return true;   // t is the pivot
            return others.stream().filter(b -> b.state.equals("committed")).anyMatch(b ->                          // a committed pivot beside t
                (rw(t, b) && txs.stream().anyMatch(o -> rw(b, o))) || (rw(b, t) && txs.stream().anyMatch(o -> rw(o, b))));
        }
        private Res abort(Tx t) { t.state = "aborted"; return ABORTED; }
    }

    // ---------- the workload: each program is correct when run alone ----------
    interface StepFn { Res run(Store db, Tx t, Map<String, Integer> m); }
    record Step(String name, StepFn fn) {}
    static Step rd(String k) { return new Step("r(" + k + ")", (db, t, m) -> { Res r = db.read(t, k); if (r instanceof Ok ok) m.put(k, ok.value()); return r; }); }
    static Step wr(String k, Function<Map<String, Integer>, Integer> f) {
        return new Step("w(" + k + ")", (db, t, m) -> { Integer v = f.apply(m); return v == null ? OK : db.write(t, k, v); });
    }
    static final Step DONE = new Step("commit", (db, t, m) -> db.commit(t));

    static List<Step> goOffCall(String a, String b, String me) { return List.of(rd(a), rd(b), wr(me, m -> m.get(a) + m.get(b) >= 2 ? 0 : null), DONE); }
    static List<Step> goOnCall(String me) { return List.of(wr(me, m -> 1), DONE); }
    static List<Step> transfer(String x, String y) { return List.of(rd(x), rd(y), wr(x, m -> m.get(x) - 1), wr(y, m -> m.get(y) + 1), DONE); }

    static final Map<String, Integer> INIT = new LinkedHashMap<>();
    static { for (String k : List.of("a1", "b1", "a2", "b2")) INIT.put(k, 1); for (String k : List.of("x", "y", "z")) INIT.put(k, 10); }
    static final List<String[]> PAIRS = List.of(new String[]{"a1", "b1"}, new String[]{"a2", "b2"});
    static final List<String> DOCTORS = List.of("a1", "b1", "a2", "b2"), ACCOUNTS = List.of("x", "y", "z");

    static List<Step> randomProgram(Random r) {
        switch (r.nextInt(3)) {
            case 0 -> { String[] p = PAIRS.get(r.nextInt(2)); return goOffCall(p[0], p[1], r.nextBoolean() ? p[0] : p[1]); }
            case 1 -> { return goOnCall(DOCTORS.get(r.nextInt(4))); }
            default -> { List<String> a = new ArrayList<>(ACCOUNTS); Collections.shuffle(a, r); return transfer(a.get(0), a.get(1)); }
        }
    }

    static class Stats { int runs, commits, aborts, writeSkew, lostMoney; String example; }

    static Stats hunt(Level level, int runs, int seed) {
        Random r = new Random(seed); Stats s = new Stats();
        for (int run = 0; run < runs; run++) {
            Store db = new Store(INIT, level);
            List<List<Step>> progs = new ArrayList<>();
            List<Tx> txs = new ArrayList<>();
            for (int i = 0; i < 4; i++) progs.add(randomProgram(r));
            for (int i = 0; i < 4; i++) txs.add(db.begin());
            int[] pc = new int[4]; List<Map<String, Integer>> mem = new ArrayList<>();
            for (int i = 0; i < 4; i++) mem.add(new HashMap<>());
            List<String> log = new ArrayList<>();
            for (int steps = 0; txs.stream().anyMatch(t -> t.state.equals("active")) && steps < 1000; steps++) {
                List<Integer> live = IntStream.range(0, 4).filter(i -> txs.get(i).state.equals("active")).boxed().toList();
                int i = live.get(r.nextInt(live.size()));                                  // random interleaving
                Step step = progs.get(i).get(pc[i]);
                Res res = step.fn().run(db, txs.get(i), mem.get(i));
                if (res instanceof Ok ok) { log.add("T" + (i + 1) + " " + step.name() + (step.name().startsWith("r") ? "=" + ok.value() : "")); pc[i]++; }
                else if (res instanceof Aborted) log.add("T" + (i + 1) + " ABORTED");
            }
            if (txs.stream().anyMatch(t -> t.state.equals("active"))) throw new IllegalStateException("stuck");
            s.runs++;
            s.commits += (int) txs.stream().filter(t -> t.state.equals("committed")).count();
            s.aborts += (int) txs.stream().filter(t -> t.state.equals("aborted")).count();
            if (PAIRS.stream().anyMatch(p -> db.value(p[0]) + db.value(p[1]) < 1)) {     // nobody on call
                s.writeSkew++;
                if (s.example == null) {
                    Map<String, Integer> fin = new LinkedHashMap<>();
                    DOCTORS.forEach(d -> fin.put(d, db.value(d)));
                    s.example = String.join("\n  ", log) + "\n  final: " + fin;
                }
            }
            if (ACCOUNTS.stream().mapToInt(db::value).sum() != 30) s.lostMoney++;           // money created or lost
        }
        return s;
    }

    public static void main(String[] args) {
        List<String> examples = new ArrayList<>();
        System.out.println("level    runs  commits  aborts  write-skew runs  lost-money runs");
        for (Level level : Level.values()) {
            Stats s = hunt(level, 5_000, 2026);
            System.out.println(String.format("%-7s %5d %8d %7d %16d %16d", level, s.runs, s.commits, s.aborts, s.writeSkew, s.lostMoney));
            if (s.example != null) examples.add("first " + level + " anomaly:\n  " + s.example);
        }
        examples.forEach(e -> System.out.println("\n" + e));
    }
}
