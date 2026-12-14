import java.util.*;

// Snapshot isolation with version chains: readers never wait, writers check at commit.
public class Mvcc {
    static final long INF = Long.MAX_VALUE;

    static class Version {                                       // visible during [begin, end)
        final int value; final long begin; long end = INF;
        Version(int value, long begin) { this.value = value; this.begin = begin; }
        public String toString() { return value + "@[" + begin + "," + (end == INF ? "∞" : String.valueOf(end)) + ")"; }
    }

    static class SiTx {
        final int id; final long start;
        final Map<String, Integer> writes = new HashMap<>();     // private until commit
        String state = "active";
        SiTx(int id, long start) { this.id = id; this.start = start; }
    }

    static class MvccStore {
        private long clock = 1;
        final Map<String, List<Version>> chains = new TreeMap<>();
        private final List<SiTx> active = new ArrayList<>();
        private int nextId = 1;
        MvccStore(Map<String, Integer> init) { init.forEach((k, v) -> chains.put(k, new ArrayList<>(List.of(new Version(v, 1))))); }

        SiTx begin() { SiTx t = new SiTx(nextId++, clock); active.add(t); return t; }   // snapshot = everything committed so far

        // Visibility rule: committed at or before my snapshot, and not yet replaced as of my snapshot.
        private static boolean visible(Version v, long snapshot) { return v.begin <= snapshot && snapshot < v.end; }

        int read(SiTx t, String key) {
            if (t.writes.containsKey(key)) return t.writes.get(key);                     // my own writes first
            List<Version> chain = chains.get(key);
            for (int i = chain.size() - 1; i >= 0; i--) if (visible(chain.get(i), t.start)) return chain.get(i).value;
            throw new NoSuchElementException(key);
        }

        int latest(String key) { List<Version> c = chains.get(key); return c.get(c.size() - 1).value; }   // newest committed

        void write(SiTx t, String key, int value) { t.writes.put(key, value); }

        boolean commit(SiTx t) {
            active.remove(t);
            if (t.writes.isEmpty()) { t.state = "committed"; System.out.println("  T" + t.id + " COMMIT (read-only)"); return true; }
            // First-committer-wins: did anyone commit a newer version of a key I wrote, after my snapshot?
            for (String k : t.writes.keySet()) {
                List<Version> c = chains.get(k);
                if (c.get(c.size() - 1).begin > t.start) {
                    t.state = "aborted";
                    System.out.println("  T" + t.id + " ABORT: " + k + " changed since my snapshot (first committer wins)");
                    return false;
                }
            }
            long ts = ++clock;
            t.writes.forEach((k, v) -> {
                List<Version> c = chains.get(k);
                c.get(c.size() - 1).end = ts;                                             // close the old version...
                c.add(new Version(v, ts));                                                // ...and append the new one
            });
            t.state = "committed"; System.out.println("  T" + t.id + " COMMIT at ts " + ts);
            return true;
        }

        // Vacuum: a version that ended at or before the oldest active snapshot is invisible to everyone, forever.
        int vacuum() {
            long horizon = active.stream().mapToLong(t -> t.start).min().orElse(clock);
            int removed = 0;
            for (List<Version> chain : chains.values()) {
                int before = chain.size();
                chain.removeIf(v -> v.end <= horizon);
                removed += before - chain.size();
            }
            return removed;
        }
    }

    public static void main(String[] args) {
        System.out.println("1. Readers never block, and see their snapshot");
        MvccStore db = new MvccStore(Map.of("a", 100));
        SiTx reader = db.begin(), writer = db.begin();
        db.write(writer, "a", 200);
        System.out.println("  T" + reader.id + " reads a = " + db.read(reader, "a") + " while T" + writer.id + " has written 200, uncommitted");
        db.commit(writer);
        System.out.println("  T" + reader.id + " reads a = " + db.read(reader, "a") + " after T" + writer.id + " committed (same snapshot)");
        SiTx late = db.begin();
        System.out.println("  T" + late.id + ", started later, reads a = " + db.read(late, "a"));
        System.out.println("  chain a: " + db.chains.get("a"));
        db.commit(reader); db.commit(late);                                               // read-only: nothing to check

        System.out.println("2. Two increments of the same key");
        SiTx t1 = db.begin(), t2 = db.begin();
        db.write(t1, "a", db.read(t1, "a") + 1);
        db.write(t2, "a", db.read(t2, "a") + 1);
        db.commit(t1); db.commit(t2);
        System.out.println("  a = " + db.latest("a") + "; chain a: " + db.chains.get("a"));

        System.out.println("3. Vacuum");
        SiTx old = db.begin();                                                            // a long-running reader
        for (int i = 0; i < 5; i++) { SiTx t = db.begin(); db.write(t, "a", db.read(t, "a") + 1); db.commit(t); }
        System.out.println("  " + db.chains.get("a").size() + " versions; vacuum removed " + db.vacuum() + " while T" + old.id + " is open");
        System.out.println("  T" + old.id + " still reads a = " + db.read(old, "a"));
        db.commit(old);
        System.out.println("  vacuum removed " + db.vacuum() + " after it ended; chain a: " + db.chains.get("a"));
    }
}
