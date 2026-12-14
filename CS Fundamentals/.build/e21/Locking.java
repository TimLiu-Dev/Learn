import java.util.*;
import java.util.function.ToIntFunction;
import java.util.stream.*;

// Two-phase locking on a tiny key-value store, driven step by step from one thread.
public class Locking {
    enum Mode { S, X }

    sealed interface Op permits R, W, U, C {}
    record R(String key) implements Op {}                                        // read (takes S)
    record W(String key, ToIntFunction<Map<String, Integer>> f) implements Op {}  // write (takes X); f sees this tx's reads
    record U(String key) implements Op {}                                        // unlock early: NOT strict
    record C() implements Op {}                                                  // commit

    static class Tx {
        final int id; final List<Op> ops;
        int pc = 0; String state = "active"; boolean shrinking = false;
        final Map<String, Integer> seen = new HashMap<>();      // values this tx read
        final Map<String, Integer> undo = new HashMap<>();      // before-images, for abort
        final Set<Integer> readFrom = new HashSet<>();          // uncommitted writers it read from
        Tx(int id, List<Op> ops) { this.id = id; this.ops = ops; }
    }

    static class LockingDb {
        final Map<String, Integer> data;
        private final Map<String, Map<Integer, Mode>> locks = new HashMap<>();   // key -> (tx -> mode)
        private final Map<Integer, Set<Integer>> waitsFor = new HashMap<>();     // tx -> txs it waits for
        private final Map<String, Integer> dirtyBy = new HashMap<>();            // key -> uncommitted writer
        final Map<Integer, Tx> txs = new TreeMap<>();
        LockingDb(Map<String, Integer> init) { data = new TreeMap<>(init); }

        // Grant if compatible: S with S only; X with nobody else. Upgrading S -> X needs to be the sole holder.
        private boolean lock(Tx t, String key, Mode mode) {
            Map<Integer, Mode> holders = locks.computeIfAbsent(key, k -> new HashMap<>());
            if (holders.get(t.id) == Mode.X || holders.get(t.id) == mode) return true;
            Set<Integer> blockers = new TreeSet<>();
            holders.forEach((id, m) -> { if (id != t.id && (mode == Mode.X || m == Mode.X)) blockers.add(id); });
            if (!blockers.isEmpty()) { waitsFor.put(t.id, blockers); return false; }
            if (t.shrinking) throw new IllegalStateException("T" + t.id + " broke 2PL: a new lock after releasing one");
            waitsFor.remove(t.id); holders.put(t.id, mode);
            return true;
        }

        private void unlock(Tx t, String key) { if (locks.containsKey(key)) locks.get(key).remove(t.id); t.shrinking = true; }
        private void releaseAll(Tx t) { locks.values().forEach(h -> h.remove(t.id)); waitsFor.remove(t.id); }

        // Depth-first search in the waits-for graph (L21): a path from start back to start is a deadlock.
        private List<Integer> cycleFrom(int start) { return dfs(start, start, new ArrayList<>(List.of(start))); }
        private List<Integer> dfs(int start, int n, List<Integer> path) {
            for (int m : waitsFor.getOrDefault(n, Set.of())) {
                if (m == start) return path;
                if (!path.contains(m)) {
                    List<Integer> next = new ArrayList<>(path); next.add(m);
                    List<Integer> found = dfs(start, m, next);
                    if (found != null) return found;
                }
            }
            return null;
        }

        void abort(Tx t, String why) {
            t.undo.forEach((k, v) -> { data.put(k, v); dirtyBy.remove(k); });   // restore before-images
            releaseAll(t); t.state = "aborted";
            System.out.println("     T" + t.id + " ABORTED (" + why + ")");
            for (Tx o : txs.values())                                           // it read our dirty data
                if (o.state.equals("active") && o.readFrom.contains(t.id)) abort(o, "cascading: read T" + t.id + "'s uncommitted write");
        }

        void step(Tx t) {
            switch (t.ops.get(t.pc)) {
                case R r -> {
                    if (!lock(t, r.key(), Mode.S)) { blocked(t, "R(" + r.key() + ")"); return; }
                    Integer w = dirtyBy.get(r.key());
                    if (w != null && w != t.id) t.readFrom.add(w);
                    t.seen.put(r.key(), data.get(r.key()));
                    System.out.println("T" + t.id + "  R(" + r.key() + ") = " + data.get(r.key())); t.pc++;
                }
                case W w -> {
                    if (!lock(t, w.key(), Mode.X)) { blocked(t, "W(" + w.key() + ")"); return; }
                    t.undo.putIfAbsent(w.key(), data.get(w.key()));
                    data.put(w.key(), w.f().applyAsInt(t.seen)); dirtyBy.put(w.key(), t.id);
                    System.out.println("T" + t.id + "  W(" + w.key() + ") = " + data.get(w.key())); t.pc++;
                }
                case U u -> { unlock(t, u.key()); System.out.println("T" + t.id + "  unlock " + u.key() + "  (still uncommitted)"); t.pc++; }
                case C c -> {
                    t.undo.keySet().forEach(dirtyBy::remove); releaseAll(t); t.state = "committed";
                    System.out.println("T" + t.id + "  COMMIT, locks released");
                }
            }
        }

        private void blocked(Tx t, String what) {
            System.out.println("T" + t.id + "  " + what + " waits for " +
                waitsFor.get(t.id).stream().map(i -> "T" + i).collect(Collectors.joining(", ")));
            List<Integer> cycle = cycleFrom(t.id);
            if (cycle == null) return;
            int victim = Collections.max(cycle);                                // youngest = highest id
            List<Integer> loop = new ArrayList<>(cycle); loop.add(cycle.get(0));
            System.out.println("     deadlock: " + loop.stream().map(i -> "T" + i).collect(Collectors.joining(" -> ")) + "; victim T" + victim);
            abort(txs.get(victim), "deadlock victim");
        }

        // Run the given order of turns; then let whoever is left finish, round-robin.
        void run(List<Tx> ts, List<Integer> turns) {
            ts.forEach(t -> txs.put(t.id, t));
            List<Integer> all = new ArrayList<>(turns);
            for (int r = 0; r < 20; r++) ts.forEach(t -> all.add(t.id));
            for (int id : all) { Tx t = txs.get(id); if (t.state.equals("active")) step(t); }
            System.out.println("  final: " + data + "   " + ts.stream().map(t -> "T" + t.id + " " + t.state).collect(Collectors.joining(", ")) + "\n");
        }
    }

    static List<Op> goOff(String me) {
        return List.of(new R("alice"), new R("bob"), new W(me, s -> s.get("alice") + s.get("bob") == 2 ? 0 : 1), new C());
    }

    public static void main(String[] args) {
        System.out.println("1. Two increments of the same key");
        new LockingDb(Map.of("a", 100)).run(List.of(
            new Tx(1, List.of(new R("a"), new W("a", s -> s.get("a") + 1), new C())),
            new Tx(2, List.of(new R("a"), new W("a", s -> s.get("a") + 1), new C()))), List.of(1, 2, 1, 2));

        System.out.println("2. Doctors on call: each goes off call only if both are on call");
        new LockingDb(Map.of("alice", 1, "bob", 1)).run(List.of(new Tx(1, goOff("alice")), new Tx(2, goOff("bob"))),
            List.of(1, 2, 1, 2, 1, 2));

        System.out.println("3. Not strict: T1 unlocks before it ends, then fails");
        LockingDb db = new LockingDb(Map.of("a", 100));
        Tx t1 = new Tx(1, List.of(new W("a", s -> 50), new U("a"), new C()));
        Tx t2 = new Tx(2, List.of(new R("a"), new C()));
        db.txs.put(1, t1); db.txs.put(2, t2);
        db.step(t1); db.step(t1); db.step(t2);
        db.abort(t1, "application error");
        System.out.println("  final: " + db.data + "   T1 " + t1.state + ", T2 " + t2.state);
    }
}
