import java.util.*;
import java.util.function.*;

// Every log record has an LSN (its position, from 1) and prev: the same transaction's previous LSN (0 = none).
public class Restart {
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
        private final Random rnd; private final Consumer<String> say;
        private final TreeMap<Integer, Page> pool = new TreeMap<>();
        final TreeMap<Integer, Integer> att = new TreeMap<>();   // tx -> lastLSN
        final TreeMap<Integer, Integer> dpt = new TreeMap<>();   // page -> recLSN
        final TreeSet<Integer> winners = new TreeSet<>();        // committed, but no END yet
        private int steps = 0;

        Recovery(Durable from, int crashAt, Random rnd, Consumer<String> say) {
            log = new ArrayList<>(from.log()); flushedLsn = log.size();
            from.disk().forEach((p, pg) -> disk.put(p, pg.copy()));
            master = from.master(); this.crashAt = crashAt; this.rnd = rnd; this.say = say;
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
            say.accept("analysis: att=" + att + " dpt=" + dpt + " committed=" + winners);
        }

        void redo() {
            int start = dpt.isEmpty() ? log.size() + 1 : Collections.min(dpt.values());  // nothing dirty: nothing to redo
            for (Rec r : log.subList(start - 1, log.size())) {
                int p; String key; int value;
                if (r instanceof Update u) { p = u.page(); key = u.key(); value = u.after(); }
                else if (r instanceof Clr c) { p = c.page(); key = c.key(); value = c.value(); }
                else continue;
                String why = !dpt.containsKey(p) ? "P" + p + " not dirty"
                    : r.lsn() < dpt.get(p) ? "LSN < recLSN " + dpt.get(p)
                    : page(p).lsn >= r.lsn() ? "pageLSN " + page(p).lsn + " >= LSN" : null;
                if (why != null) { say.accept("redo: skip " + r.lsn() + " (" + why + ")"); continue; }
                step(); page(p).data.put(key, value); page(p).lsn = r.lsn();
                say.accept("redo: " + r.lsn() + " sets " + key + "=" + value + " on P" + p);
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
                        say.accept("undo: " + c); maybeFlushPage(); yield u.prev();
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

    static Recovery restart(Durable d, Random rnd, Consumer<String> say) { return new Recovery(d, 0, rnd, say).run(); }

    public static void main(String[] args) {
        List<Rec> log = List.of(                                 // exactly what survived Aries.java's crash
            new Update(1, 1, 0, 0, "a", 0, 10), new Update(2, 2, 0, 1, "c", 0, 20), new Update(3, 1, 1, 0, "b", 0, 11),
            new CkBegin(4), new CkEnd(5, new TreeMap<>(Map.of(1, 3, 2, 2)), new TreeMap<>(Map.of(0, 1, 1, 2))),
            new Update(6, 2, 2, 1, "d", 0, 21), new Commit(7, 1, 3), new End(8, 1, 7), new Update(9, 3, 0, 0, "b", 11, 30),
            new Abort(10, 2, 6), new Clr(11, 2, 10, 1, "d", 0, 2), new Clr(12, 2, 11, 1, "c", 0, 0), new End(13, 2, 12),
            new Update(14, 3, 9, 1, "c", 0, 31));
        Map<Integer, Page> disk = Map.of(0, new Page(new TreeMap<>(Map.of("a", 10, "b", 30)), 9),
                                         1, new Page(new TreeMap<>(Map.of("c", 20, "d", 21)), 6));
        Durable crashed = new Durable(log, disk, 4);

        Recovery r = restart(crashed, new Random(0), System.out::println);
        TreeMap<String, Integer> want = r.state();
        System.out.println("recovered: " + want);
        r.log.subList(log.size(), r.log.size()).forEach(x -> System.out.println("   new log record " + x));

        int runs = 0, bad = 0, maxClrs = 0, resumed = 0;
        for (long seed = 1; seed <= 20; seed++) {                // seeds decide when pages get flushed
            for (int j = 1; ; j++) {                             // crash before step 1, 2, ... until it finishes
                Recovery first = new Recovery(crashed, j, new Random(seed), s -> {});
                Durable after;
                try { first.run(); break; } catch (Crash c) { after = first.durable(); }
                Recovery second = restart(after, new Random(seed), s -> {});
                runs++;
                if (after.log().stream().anyMatch(x -> x instanceof Clr c && c.tx() == 3)) resumed++;  // T3's undo had begun and survived
                if (!second.state().equals(want)) bad++;
                Map<String, Integer> clrs = new HashMap<>();
                for (Rec x : second.log) if (x instanceof Clr c) clrs.merge(c.tx() + "/" + c.undoNext(), 1, Integer::sum);
                maxClrs = Math.max(maxClrs, Collections.max(clrs.values()));
            }
        }
        System.out.println("crash during recovery, then recover again: " + runs + " runs, " + bad + " wrong");
        System.out.println(resumed + " runs found T3's undo half done; at most " + maxClrs + " CLR per undone update");
    }
}
