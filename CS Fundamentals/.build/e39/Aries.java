import java.util.*;
import java.util.function.IntFunction;

// Every log record has an LSN (its position, from 1) and prev: the same transaction's previous LSN (0 = none).
public class Aries {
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

    static int pageOf(String key) { return (key.charAt(0) - 'a') / 2; }     // a, b live on P0; c, d on P1

    static class Db {
        // Survives a crash:
        final TreeMap<Integer, Page> disk = new TreeMap<>(Map.of(
            0, new Page(new TreeMap<>(Map.of("a", 0, "b", 0)), 0),
            1, new Page(new TreeMap<>(Map.of("c", 0, "d", 0)), 0)));
        final List<Rec> log = new ArrayList<>();
        int flushedLsn = 0;                                      // log records 1..flushedLsn are on disk
        int master = 0;                                          // LSN of the last complete CHECKPOINT-BEGIN
        // Lost in a crash:
        final TreeMap<Integer, Page> pool = new TreeMap<>();     // the buffer pool
        final TreeMap<Integer, Integer> att = new TreeMap<>();   // active transactions: tx -> lastLSN
        final TreeMap<Integer, Integer> dpt = new TreeMap<>();   // dirty pages: page -> recLSN

        private <R extends Rec> R append(IntFunction<R> make) {
            R r = make.apply(log.size() + 1); log.add(r);
            if (r.tx() != 0) att.put(r.tx(), r.lsn());
            return r;
        }
        private Page page(int p) { return pool.computeIfAbsent(p, k -> disk.get(k).copy()); }
        private void apply(int p, String key, int value, int lsn) {
            Page pg = page(p); pg.data.put(key, value); pg.lsn = lsn;
            dpt.putIfAbsent(p, lsn);                             // recLSN: first record that dirtied it
        }
        void flushLog() { flushedLsn = log.size(); }

        void update(int tx, String key, int value) {
            int p = pageOf(key);
            int before = page(p).data.get(key);
            Update r = append(lsn -> new Update(lsn, tx, att.getOrDefault(tx, 0), p, key, before, value));
            apply(p, key, value, r.lsn());
        }
        void commit(int tx) {
            append(lsn -> new Commit(lsn, tx, att.get(tx)));
            flushLog();                                          // durable now: safe to tell the client
            append(lsn -> new End(lsn, tx, att.get(tx))); att.remove(tx);
        }
        void abort(int tx) {
            int next = append(lsn -> new Abort(lsn, tx, att.get(tx))).prev();
            while (next != 0) {                                  // walk the prev chain backwards
                Update u = (Update) log.get(next - 1);
                Clr c = append(lsn -> new Clr(lsn, tx, att.get(tx), u.page(), u.key(), u.before(), u.prev()));
                apply(u.page(), u.key(), u.before(), c.lsn());
                next = u.prev();
            }
            append(lsn -> new End(lsn, tx, att.get(tx))); att.remove(tx);
        }
        void flushPage(int p) {
            Page pg = pool.get(p);
            if (flushedLsn < pg.lsn) {
                System.out.println("   WAL rule: pageLSN " + pg.lsn + " > flushedLSN " + flushedLsn + ", flush log first");
                flushLog();
            }
            disk.put(p, pg.copy()); dpt.remove(p);
        }
        void checkpoint() {                                      // fuzzy: nobody waits
            CkBegin begin = append(CkBegin::new);
            append(lsn -> new CkEnd(lsn, new TreeMap<>(att), new TreeMap<>(dpt)));
            flushLog(); master = begin.lsn();
        }
    }

    public static void main(String[] args) {
        Db db = new Db();
        db.update(1, "a", 10); db.update(2, "c", 20); db.update(1, "b", 11);
        db.checkpoint();
        db.update(2, "d", 21);
        db.commit(1);
        System.out.println("flush P1 while T2 is running (steal):"); db.flushPage(1);
        db.update(3, "b", 30);
        db.abort(2);
        db.update(3, "c", 31);
        System.out.println("flush P0:"); db.flushPage(0);
        db.update(3, "a", 32);
        System.out.println("before the crash: att=" + db.att + " dpt=" + db.dpt + " flushedLSN=" + db.flushedLsn);
        db.pool.forEach((p, pg) -> System.out.println("   buffer P" + p + " " + pg));
        System.out.println("--- crash: the buffer pool, ATT, DPT and log records after " + db.flushedLsn + " are gone ---");
        System.out.println("master record -> " + db.master);
        db.log.subList(0, db.flushedLsn).forEach(r -> System.out.println("   " + r));
        db.disk.forEach((p, pg) -> System.out.println("   disk P" + p + " " + pg));
    }
}
