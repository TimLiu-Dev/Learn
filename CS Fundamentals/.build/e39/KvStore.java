import java.util.*;
import java.util.function.*;

// Every log record has an LSN (its position, from 1) and prev: the same transaction's previous LSN (0 = none).
public class KvStore {
    sealed interface Rec permits Update, Clr, Commit, Abort, End, CkBegin, CkEnd {
        int lsn(); default int tx() { return 0; } default int prev() { return 0; }
    }
    record Update(int lsn, int tx, int prev, int page, String key, int before, int after) implements Rec {
        public String toString() { return lsn + " T" + tx + " UPDATE P" + page + " " + key + ": " + before + "→" + after + " prev=" + prev; }
    }
    record Clr(int lsn, int tx, int prev, int page, String key, int value, int undoNext) implements Rec {
        public String toString() { return lsn + " T" + tx + " CLR P" + page + " " + key + "=" + value + " prev=" + prev + " undoNext=" + undoNext; }
    }
    record Commit(int lsn, int tx, int prev) implements Rec {
        public String toString() { return lsn + " T" + tx + " COMMIT prev=" + prev; }
    }
    record Abort(int lsn, int tx, int prev) implements Rec {
        public String toString() { return lsn + " T" + tx + " ABORT prev=" + prev; }
    }
    record End(int lsn, int tx, int prev) implements Rec {
        public String toString() { return lsn + " T" + tx + " END prev=" + prev; }
    }
    record CkBegin(int lsn) implements Rec {
        public String toString() { return lsn + " CHECKPOINT-BEGIN"; }
    }
    record CkEnd(int lsn, Map<Integer, Integer> att, Map<Integer, Integer> dpt) implements Rec {
        public String toString() { return lsn + " CHECKPOINT-END att=" + att + " dpt=" + dpt; }
    }

    static class Page {
        final TreeMap<String, Integer> data; int lsn;
        Page(TreeMap<String, Integer> data, int lsn) { this.data = data; this.lsn = lsn; }
        Page copy() { return new Page(new TreeMap<>(data), lsn); }
        public String toString() { return data + " pageLSN=" + lsn; }
    }


    record Durable(List<Rec> log, Map<Integer, Page> disk, int master) {}  // what a crash leaves
    static class Crash extends RuntimeException {}

    static class Recovery {
        final List<Rec> log; int flushedLsn;
        final TreeMap<Integer, Page> disk = new TreeMap<>();
        private final int master, crashAt;
        private final Random rnd; private final Bug bug;
        private final TreeMap<Integer, Page> pool = new TreeMap<>();
        final TreeMap<Integer, Integer> att = new TreeMap<>();   // tx -> lastLSN
        final TreeMap<Integer, Integer> dpt = new TreeMap<>();   // page -> recLSN
        final TreeSet<Integer> winners = new TreeSet<>();        // committed, but no END yet
        private int steps = 0;

        Recovery(Durable from, int crashAt, Random rnd, Bug bug) {
            log = new ArrayList<>(from.log()); flushedLsn = log.size();
            from.disk().forEach((p, pg) -> disk.put(p, pg.copy()));
            master = from.master(); this.crashAt = crashAt; this.rnd = rnd; this.bug = bug;
        }
        private void step() { if (++steps == crashAt) throw new Crash(); }
        Durable durable() {
            TreeMap<Integer, Page> d = new TreeMap<>();
            disk.forEach((p, pg) -> d.put(p, pg.copy()));
            return new Durable(new ArrayList<>(log.subList(0, flushedLsn)), d, master);
        }
        private Page page(int p) { return pool.computeIfAbsent(p, k -> disk.get(k).copy()); }
        private void flushLog() { if (flushedLsn < log.size()) { step(); flushedLsn = log.size(); } }
        private void maybeFlushPage() {                          // the buffer pool may write a page any time
            if (pool.isEmpty() || rnd.nextInt(3) != 0) return;
            int p = new ArrayList<>(pool.keySet()).get(rnd.nextInt(pool.size()));
            if (flushedLsn < pool.get(p).lsn) flushLog();        // still the WAL rule
            step(); disk.put(p, pool.get(p).copy());
        }
        private <R extends Rec> R append(IntFunction<R> make) {
            step(); R r = make.apply(log.size() + 1); log.add(r); att.put(r.tx(), r.lsn()); return r;
        }

        void analysis() {
            if (master < log.size() && log.get(master) instanceof CkEnd e) { att.putAll(e.att()); dpt.putAll(e.dpt()); }
            for (Rec r : log.subList(Math.max(master - 1, 0), log.size())) {
                switch (r) {
                    case End e -> { att.remove(e.tx()); winners.remove(e.tx()); }
                    case CkBegin b -> {}
                    case CkEnd e -> {}
                    default -> {
                        att.put(r.tx(), r.lsn());
                        if (r instanceof Commit) winners.add(r.tx());
                        if (r instanceof Update u) dpt.putIfAbsent(u.page(), u.lsn());
                        if (r instanceof Clr c) dpt.putIfAbsent(c.page(), c.lsn());
                    }
                }
            }
        }

        void redo() {
            int start = dpt.isEmpty() ? log.size() + 1 : Collections.min(dpt.values());  // nothing dirty: nothing to redo
            for (Rec r : log.subList(start - 1, log.size())) {
                int p; String key; int value;
                if (r instanceof Update u) { p = u.page(); key = u.key(); value = u.after(); }
                else if (r instanceof Clr c && bug != Bug.SKIP_CLR_REDO) { p = c.page(); key = c.key(); value = c.value(); }
                else continue;
                String why = !dpt.containsKey(p) ? "P" + p + " not dirty"
                    : r.lsn() < dpt.get(p) ? "LSN < recLSN " + dpt.get(p)
                    : page(p).lsn >= r.lsn() ? "pageLSN " + page(p).lsn + " >= LSN" : null;
                if (why != null) continue;
                step(); page(p).data.put(key, value); page(p).lsn = r.lsn();
                maybeFlushPage();
            }
            for (int tx : winners) { append(lsn -> new End(lsn, tx, att.get(tx))); att.remove(tx); }
        }

        void undo() {
            TreeMap<Integer, Integer> next = new TreeMap<>(att);  // loser -> next LSN to undo
            while (!next.isEmpty()) {
                var e = Collections.max(next.entrySet(), Map.Entry.comparingByValue());  // largest LSN first
                int tx = e.getKey();
                Rec r = log.get(e.getValue() - 1);
                int n = switch (r) {
                    case Update u -> {
                        Clr c = append(lsn -> new Clr(lsn, tx, att.get(tx), u.page(), u.key(), u.before(), u.prev()));
                        page(u.page()).data.put(u.key(), u.before()); page(u.page()).lsn = c.lsn();
                        maybeFlushPage(); yield u.prev();
                    }
                    case Clr c -> c.undoNext();                  // already compensated: jump over it
                    default -> r.prev();                          // ABORT: keep walking
                };
                if (n == 0) { append(lsn -> new End(lsn, tx, att.get(tx))); att.remove(tx); next.remove(tx); }
                else next.put(tx, n);
            }
            flushLog();
        }

        Recovery run() { analysis(); redo(); undo(); return this; }

        TreeMap<String, Integer> state() {
            TreeMap<String, Integer> m = new TreeMap<>();
            for (int p : disk.keySet()) m.putAll(page(p).data);
            return m;
        }
    }

    enum Bug {
        NONE("correct"), NO_WAL_RULE("page before its log"), ACK_BEFORE_FLUSH("ack before log flush"), SKIP_CLR_REDO("redo skips CLRs");
        final String label;
        Bug(String label) { this.label = label; }
    }

    static int pageOf(String key) { return (key.charAt(0) - 'a') / 2; }     // a, b live on P0; c, d on P1
    static List<String> keysOn(int p) { return List.of("abcd".substring(2 * p, 2 * p + 1), "abcd".substring(2 * p + 1, 2 * p + 2)); }

    static class Store {
        private final List<Rec> log = new ArrayList<>(); private int flushedLsn = 0, master = 0;
        private final TreeMap<Integer, Page> disk = new TreeMap<>();
        private final TreeMap<Integer, Page> pool = new TreeMap<>();
        private final TreeMap<Integer, Integer> att = new TreeMap<>(), dpt = new TreeMap<>();
        final Set<Integer> acked = new LinkedHashSet<>();
        private final int crashAt; private final Bug bug;
        int steps = 0;

        Store(int crashAt, Bug bug) {
            this.crashAt = crashAt; this.bug = bug;
            for (int p = 0; p <= 1; p++) {
                TreeMap<String, Integer> data = new TreeMap<>();
                for (String k : keysOn(p)) data.put(k, 0);
                disk.put(p, new Page(data, 0));
            }
        }
        private void step() { if (++steps == crashAt) throw new Crash(); }
        Durable durable() {
            TreeMap<Integer, Page> d = new TreeMap<>();
            disk.forEach((p, pg) -> d.put(p, pg.copy()));
            return new Durable(new ArrayList<>(log.subList(0, flushedLsn)), d, master);
        }
        List<Integer> dirtyPages() { return new ArrayList<>(dpt.keySet()); }
        private Page page(int p) { return pool.computeIfAbsent(p, k -> disk.get(k).copy()); }
        private <R extends Rec> R append(IntFunction<R> make) {
            step(); R r = make.apply(log.size() + 1); log.add(r);
            if (r.tx() != 0) att.put(r.tx(), r.lsn());
            return r;
        }
        private void apply(int p, String key, int value, int lsn) {
            page(p).data.put(key, value); page(p).lsn = lsn; dpt.putIfAbsent(p, lsn);
        }
        private void flushLog() { if (flushedLsn < log.size()) { step(); flushedLsn = log.size(); } }

        void update(int tx, String key, int value) {
            int p = pageOf(key);
            int before = page(p).data.get(key);
            Update r = append(lsn -> new Update(lsn, tx, att.getOrDefault(tx, 0), p, key, before, value));
            apply(p, key, value, r.lsn());
        }
        void commit(int tx) {
            append(lsn -> new Commit(lsn, tx, att.get(tx)));
            if (bug == Bug.ACK_BEFORE_FLUSH) { step(); acked.add(tx); flushLog(); } else { flushLog(); step(); acked.add(tx); }
            append(lsn -> new End(lsn, tx, att.get(tx))); att.remove(tx);
        }
        void abort(int tx) {
            int next = append(lsn -> new Abort(lsn, tx, att.get(tx))).prev();
            while (next != 0) {
                Update u = (Update) log.get(next - 1);
                Clr c = append(lsn -> new Clr(lsn, tx, att.get(tx), u.page(), u.key(), u.before(), u.prev()));
                apply(u.page(), u.key(), u.before(), c.lsn()); next = u.prev();
            }
            append(lsn -> new End(lsn, tx, att.get(tx))); att.remove(tx);
        }
        void flushPage(int p) {
            if (bug != Bug.NO_WAL_RULE && flushedLsn < page(p).lsn) flushLog();
            step(); disk.put(p, page(p).copy()); dpt.remove(p);
        }
        void checkpoint() {
            CkBegin begin = append(CkBegin::new);
            append(lsn -> new CkEnd(lsn, new TreeMap<>(att), new TreeMap<>(dpt)));
            flushLog(); step(); master = begin.lsn();            // the master record is the last write
        }
    }

    // A random but repeatable mix: four transactions, strict 2PL write locks, page flushes and checkpoints.
    static void workload(Store db, long seed) {
        Random rnd = new Random(seed);
        Map<String, Integer> locks = new HashMap<>(); Map<Integer, Integer> written = new HashMap<>(); Set<Integer> done = new HashSet<>();
        for (int i = 0; i < 16; i++) {
            List<Integer> live = new ArrayList<>();
            for (int t = 1; t <= 4; t++) if (!done.contains(t)) live.add(t);
            int choice = rnd.nextInt(10);
            if (choice < 5 && !live.isEmpty()) {
                int tx = live.get(rnd.nextInt(live.size()));
                String key = String.valueOf("abcd".charAt(rnd.nextInt(4)));
                if (locks.computeIfAbsent(key, k -> tx) == tx) { db.update(tx, key, 10 * tx + rnd.nextInt(10)); written.merge(tx, 1, Integer::sum); }
            } else if (choice < 8 && !written.isEmpty()) {
                List<Integer> ws = new ArrayList<>(new TreeSet<>(written.keySet()));
                int tx = ws.get(rnd.nextInt(ws.size()));
                if (rnd.nextInt(3) == 0) db.abort(tx); else db.commit(tx);
                written.remove(tx); done.add(tx); locks.values().removeIf(v -> v == tx);
            } else if (choice < 9 && !db.dirtyPages().isEmpty()) {
                db.flushPage(db.dirtyPages().get(rnd.nextInt(db.dirtyPages().size())));
            } else db.checkpoint();
        }
    }

    static TreeMap<String, Integer> expected(List<Rec> log) {   // the oracle: committed updates, in log order
        Set<Integer> winners = new HashSet<>();
        for (Rec r : log) if (r instanceof Commit c) winners.add(c.tx());
        TreeMap<String, Integer> m = new TreeMap<>(Map.of("a", 0, "b", 0, "c", 0, "d", 0));
        for (Rec r : log) if (r instanceof Update u && winners.contains(u.tx())) m.put(u.key(), u.after());
        return m;
    }

    public static void main(String[] args) {
        System.out.println(String.format("%-21s %6s %8s  %s", "store", "seeds", "crashes", "failures"));
        for (Bug bug : Bug.values()) {
            int crashes = 0, failures = 0; String first = "";
            for (long seed = 1; seed <= 200; seed++) {
                Store full = new Store(0, bug); workload(full, seed);
                int points = full.steps + 1;
                for (int k = 1; k <= points; k++) {
                    Store db = new Store(k, bug);
                    try { workload(db, seed); } catch (Crash e) { }
                    Durable crashed = db.durable(); crashes++;
                    Random rnd = new Random(seed * 1000 + k);
                    Recovery r1 = new Recovery(crashed, 1 + rnd.nextInt(40), rnd, bug);   // crash again during recovery...
                    Durable after;
                    try { r1.run(); after = r1.durable(); } catch (Crash e) { after = r1.durable(); }
                    var got = new Recovery(after, 0, rnd, bug).run().state();         // ...then recover for real
                    var want = expected(crashed.log());
                    List<String> lost = new ArrayList<>();
                    for (int tx : db.acked)
                        if (crashed.log().stream().noneMatch(x -> x instanceof Commit c && c.tx() == tx)) lost.add(String.valueOf(tx));
                    if (!got.equals(want) || !lost.isEmpty()) {
                        failures++;
                        if (first.isEmpty()) first = "seed " + seed + ", crash at " + k + ": got " + got + " want " + want
                            + (lost.isEmpty() ? "" : ", acked T" + String.join(", ", lost) + " lost");
                    }
                }
            }
            System.out.println(String.format("%-21s %6d %8d  %d", bug.label, 200, crashes, failures));
            if (!first.isEmpty()) System.out.println("    first: " + first);
        }
    }
}
