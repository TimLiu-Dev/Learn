import java.util.*;

// One page per key. The disk and the flushed part of the log survive a crash; the buffer pool does not.
public class Policies {
    sealed interface Rec permits Update, Commit { int tx(); }
    record Update(int tx, String key, int before, int after) implements Rec {}
    record Commit(int tx) implements Rec {}

    record Mode(String name, boolean walRule, boolean flushBeforeAck, boolean redo, boolean undo) {}

    static class Crash extends RuntimeException {}

    static class Db {
        final TreeMap<String, Integer> disk = new TreeMap<>(Map.of("a", 0, "b", 0));
        final List<Rec> log = new ArrayList<>();
        int flushed = 0;                                   // log.subList(0, flushed) is on disk
        final Set<Integer> acked = new LinkedHashSet<>();  // commits we told the client about
        final List<String> trace = new ArrayList<>();
        private final TreeMap<String, Integer> buffer = new TreeMap<>(disk);
        private final Mode mode; private final int crashAt;
        private int steps = 0;

        Db(Mode mode, int crashAt) { this.mode = mode; this.crashAt = crashAt; }

        private void step(String what) {                   // crashAt = k: crash just before step k
            if (++steps == crashAt) throw new Crash();
            trace.add(String.format("%2d  %s", steps, what));
        }
        void write(int tx, String key, int value) {
            step("T" + tx + " log update " + key + ": " + buffer.get(key) + "→" + value);
            log.add(new Update(tx, key, buffer.get(key), value)); buffer.put(key, value);
        }
        void commit(int tx) {
            step("T" + tx + " log COMMIT"); log.add(new Commit(tx));
            if (mode.flushBeforeAck()) { flushLog(); step("T" + tx + " ack to client"); acked.add(tx); }
            else { step("T" + tx + " ack to client"); acked.add(tx); flushLog(); }
        }
        private void flushLog() {
            if (flushed == log.size()) return;
            step("flush log through record " + log.size()); flushed = log.size();
        }
        void flushPage(String key) {
            if (mode.walRule()) flushLog();                // write-ahead: log first, then the page
            step("write page " + key + "=" + buffer.get(key) + " to disk"); disk.put(key, buffer.get(key));
        }
    }

    static void workload(Db db) {
        db.write(1, "a", 10);
        db.commit(1);
        db.write(2, "b", 20);
        db.flushPage("b");                                 // STEAL: T2 hasn't committed
        db.write(2, "a", 15);
        db.flushPage("a");
        db.commit(2);
    }

    static Set<Integer> winners(List<Rec> log) {
        Set<Integer> w = new HashSet<>();
        for (Rec r : log) if (r instanceof Commit c) w.add(c.tx());
        return w;
    }

    static List<Update> updates(List<Rec> log) {
        List<Update> us = new ArrayList<>();
        for (Rec r : log) if (r instanceof Update u) us.add(u);
        return us;
    }

    static TreeMap<String, Integer> recover(Mode mode, Map<String, Integer> disk, List<Rec> log) {
        TreeMap<String, Integer> d = new TreeMap<>(disk);
        Set<Integer> winners = winners(log);
        List<Update> updates = updates(log);
        if (mode.redo()) for (Update u : updates) if (mode.undo() || winners.contains(u.tx())) d.put(u.key(), u.after());
        if (mode.undo()) for (Update u : updates.reversed()) if (!winners.contains(u.tx())) d.put(u.key(), u.before());
        return d;
    }

    static TreeMap<String, Integer> expected(List<Rec> log) {   // the oracle: committed writes only
        Set<Integer> winners = winners(log);
        TreeMap<String, Integer> m = new TreeMap<>(Map.of("a", 0, "b", 0));
        for (Update u : updates(log)) if (winners.contains(u.tx())) m.put(u.key(), u.after());
        return m;
    }

    public static void main(String[] args) {
        List<Mode> modes = List.of(
            new Mode("WAL, undo + redo", true, true, true, true), new Mode("no undo", true, true, true, false),
            new Mode("no redo", true, true, false, true), new Mode("page before log", false, true, true, true),
            new Mode("ack before flush", true, false, true, true));
        Db full = new Db(modes.get(0), 0);
        workload(full);
        full.trace.forEach(System.out::println);
        int points = full.trace.size() + 1;
        System.out.println("crash points: " + points + " (before each step, and after the last)");
        for (Mode mode : modes) {
            int ok = 0; String firstBad = "";
            for (int k = 1; k <= points; k++) {
                Db db = new Db(mode, k);
                try { workload(db); } catch (Crash e) { }
                List<Rec> stable = db.log.subList(0, db.flushed);
                var got = recover(mode, db.disk, stable); var want = expected(stable);
                Set<Integer> winners = winners(stable);
                List<String> lost = new ArrayList<>();
                for (int tx : db.acked) if (!winners.contains(tx)) lost.add(String.valueOf(tx));
                if (got.equals(want) && lost.isEmpty()) ok++;
                else if (firstBad.isEmpty())
                    firstBad = "crash at " + k + ": got " + got + " want " + want
                        + (lost.isEmpty() ? "" : ", acked T" + String.join(", ", lost) + " lost");
            }
            System.out.println(String.format("%-17s %2d/%d ok  %s", mode.name(), ok, points, firstBad).stripTrailing());
        }
    }
}
