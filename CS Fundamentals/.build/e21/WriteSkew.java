import java.util.*;
import java.util.stream.*;

// Write skew under snapshot isolation, and a simplified SSI check that catches it.
public class WriteSkew {
    static class Tx {
        final int id; final long start;
        final Set<String> reads = new HashSet<>();
        final Map<String, Integer> writes = new HashMap<>();
        long commitTs = Long.MAX_VALUE;                   // MAX = still running
        String state = "active";
        Tx(int id, long start) { this.id = id; this.start = start; }
    }
    record Ver(int value, long ts) {}                     // (value, commit ts)

    static class SnapshotDb {
        private long clock = 1;
        private final Map<String, List<Ver>> chains = new HashMap<>();
        private final List<Tx> txs = new ArrayList<>();
        private final boolean ssi;
        SnapshotDb(Map<String, Integer> init, boolean ssi) {
            this.ssi = ssi;
            init.forEach((k, v) -> chains.put(k, new ArrayList<>(List.of(new Ver(v, 1)))));
        }

        Tx begin() { Tx t = new Tx(txs.size() + 1, clock); txs.add(t); return t; }
        int read(Tx t, String k) {
            t.reads.add(k);
            if (t.writes.containsKey(k)) return t.writes.get(k);
            List<Ver> c = chains.get(k);
            for (int i = c.size() - 1; i >= 0; i--) if (c.get(i).ts() <= t.start) return c.get(i).value();   // snapshot read
            throw new NoSuchElementException(k);
        }
        void write(Tx t, String k, int v) { t.writes.put(k, v); }
        int latest(String k) { List<Ver> c = chains.get(k); return c.get(c.size() - 1).value(); }

        // Two transactions are concurrent if neither committed before the other started.
        private boolean concurrent(Tx a, Tx b) {
            return a != b && !a.state.equals("aborted") && !b.state.equals("aborted") && a.start < b.commitTs && b.start < a.commitTs;
        }
        // a -rw-> b: a read a key that b writes, and a's snapshot can't see b's write. So a "runs before" b.
        private boolean rw(Tx a, Tx b) { return concurrent(a, b) && a.reads.stream().anyMatch(b.writes::containsKey); }

        boolean commit(Tx t) {
            for (String k : t.writes.keySet()) {
                List<Ver> c = chains.get(k);
                if (c.get(c.size() - 1).ts() > t.start) return abort(t, "first committer wins");
            }
            if (ssi) {
                List<Tx> others = txs.stream().filter(o -> concurrent(o, t)).toList();
                List<Tx> in = others.stream().filter(o -> rw(o, t)).toList(), out = others.stream().filter(o -> rw(t, o)).toList();
                if (!in.isEmpty() && !out.isEmpty())                                      // t is the pivot
                    return abort(t, "pivot: rw in from " + names(in) + ", out to " + names(out));
                for (Tx b : others) {                                                     // a committed pivot next to t
                    if (!b.state.equals("committed")) continue;
                    if (rw(t, b) && txs.stream().anyMatch(o -> rw(b, o))) return abort(t, "T" + b.id + " is a committed pivot");
                    if (rw(b, t) && txs.stream().anyMatch(o -> rw(o, b))) return abort(t, "T" + b.id + " is a committed pivot");
                }
            }
            t.commitTs = ++clock; t.state = "committed";
            t.writes.forEach((k, v) -> chains.get(k).add(new Ver(v, t.commitTs)));
            System.out.println("  T" + t.id + " COMMIT");
            return true;
        }
        private static String names(List<Tx> ts) { return ts.stream().map(x -> "T" + x.id).collect(Collectors.joining(", ")); }
        private boolean abort(Tx t, String why) { t.state = "aborted"; System.out.println("  T" + t.id + " ABORT (" + why + ")"); return false; }
    }

    // The doctors' rule: you may go off call only if someone else stays on call.
    static void goOffCall(SnapshotDb db, Tx t, String me) {
        int onCall = db.read(t, "alice") + db.read(t, "bob");
        if (onCall >= 2) db.write(t, me, 0);
    }

    static void doctors(boolean ssi) {
        SnapshotDb db = new SnapshotDb(Map.of("alice", 1, "bob", 1), ssi);
        Tx t1 = db.begin(), t2 = db.begin();
        goOffCall(db, t1, "alice");          // both read 2 on call, from the same snapshot...
        goOffCall(db, t2, "bob");
        db.commit(t1); db.commit(t2);        // ...and write DIFFERENT rows, so first-committer-wins never fires
        System.out.println("  on call now: " + (db.latest("alice") + db.latest("bob")));
    }

    public static void main(String[] args) {
        System.out.println("1. Doctors under snapshot isolation"); doctors(false);
        System.out.println("2. Doctors under SI + simplified SSI"); doctors(true);

        System.out.println("3. Disjoint work under SSI: no reason to abort");
        SnapshotDb db = new SnapshotDb(Map.of("x", 0, "y", 0), true);
        Tx t1 = db.begin(), t2 = db.begin();
        db.write(t1, "x", db.read(t1, "x") + 1);
        db.write(t2, "y", db.read(t2, "y") + 1);
        db.commit(t1); db.commit(t2);
        System.out.println("  x = " + db.latest("x") + ", y = " + db.latest("y"));
    }
}
