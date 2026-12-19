import java.util.*;

public class Practice {
    sealed interface Rec permits Update, Clr, Abort, End { int lsn(); int tx(); int prev(); }
    record Update(int lsn, int tx, int prev, String key, int before, int after) implements Rec {}
    record Clr(int lsn, int tx, int prev, String key, int value, int undoNext) implements Rec {}
    record Abort(int lsn, int tx, int prev) implements Rec {}
    record End(int lsn, int tx, int prev) implements Rec {}

    static void abort(List<Rec> log, Map<String, Integer> data, int tx) {
        int last = 0;
        for (Rec r : log) if (r.tx() == tx) last = r.lsn();               // the transaction's newest record
        log.add(new Abort(log.size() + 1, tx, last)); last = log.size();
        int next = log.get(last - 1).prev();
        while (next != 0) {
            Update u = (Update) log.get(next - 1);
            data.put(u.key(), u.before());
            log.add(new Clr(log.size() + 1, tx, last, u.key(), u.before(), u.prev())); last = log.size();
            next = u.prev();
        }
        log.add(new End(log.size() + 1, tx, last));
    }

    // CHECKS
    static List<Rec> log() {
        return new ArrayList<>(List.of(new Update(1, 1, 0, "a", 0, 5), new Update(2, 2, 0, "c", 0, 7),
                                       new Update(3, 1, 1, "a", 5, 6), new Update(4, 1, 3, "b", 0, 9)));
    }
    static Map<String, Integer> data() { return new TreeMap<>(Map.of("a", 6, "b", 9, "c", 7)); }

    static List<Object> after4(List<Rec> log, java.util.function.Function<Rec, Object> f) {
        List<Object> out = new ArrayList<>();
        for (Rec r : log.subList(4, log.size())) out.add(f.apply(r));
        return out;
    }

    public static void main(String[] args) {
        check("abort appends ABORT, one CLR per update, then END", "[Abort, Clr, Clr, Clr, End] [5, 6, 7, 8, 9]", () -> {
            List<Rec> log = log(); abort(log, data(), 1);
            return after4(log, r -> r.getClass().getSimpleName()) + " " + after4(log, Rec::lsn);
        });
        check("CLRs undo newest first and restore before images", "[b=0, a=5, a=0] {a=0, b=0, c=7}", () -> {
            List<Rec> log = log(); Map<String, Integer> data = data(); abort(log, data, 1);
            List<String> clrs = new ArrayList<>();
            for (Rec r : log) if (r instanceof Clr c) clrs.add(c.key() + "=" + c.value());
            return clrs + " " + data;
        });
        check("undoNext points at the next update still to undo", "[3, 1, 0]", () -> {
            List<Rec> log = log(); abort(log, data(), 1);
            List<Integer> next = new ArrayList<>();
            for (Rec r : log) if (r instanceof Clr c) next.add(c.undoNext());
            return next.toString();
        });
        check("prev chains the transaction's own records", "[4, 5, 6, 7, 8]", () -> {
            List<Rec> log = log(); abort(log, data(), 1);
            return after4(log, Rec::prev).toString();
        });
        check("aborting T2 skips T1's records", "[2, 5, 6] {a=6, b=9, c=0}", () -> {
            List<Rec> log = log(); Map<String, Integer> data = data(); abort(log, data, 2);
            return after4(log, Rec::prev) + " " + data;
        });
    }

    interface Check { Object get() throws Exception; }

    static void check(String name, Object expected, Check actual) {
        try {
            Object got = actual.get();
            System.out.println(Objects.equals(expected, got) ? "PASS " + name : "FAIL " + name + ": expected <" + expected + "> but was <" + got + ">");
        } catch (Exception e) {
            System.out.println("FAIL " + name + ": threw " + e);
        }
    }
    // END CHECKS
}
