import java.util.*;

public class Practice {
    sealed interface Rec permits Update, Commit, End, CkEnd { int lsn(); }
    record Update(int lsn, int tx, int page) implements Rec {}
    record Commit(int lsn, int tx) implements Rec {}
    record End(int lsn, int tx) implements Rec {}
    record CkEnd(int lsn, Map<Integer, Integer> att, Map<Integer, Integer> dpt) implements Rec {}

    record Tables(Map<Integer, Integer> att, Map<Integer, Integer> dpt, Set<Integer> committed) {}

    static Tables analysis(List<Rec> log) {
        throw new UnsupportedOperationException("TODO: start from the CkEnd's tables, then scan forward");
    }

    static boolean shouldRedo(int lsn, int page, Map<Integer, Integer> dpt, int pageLsn) {
        throw new UnsupportedOperationException("TODO: dirty, not older than recLSN, and newer than the page on disk");
    }

    // CHECKS
    static final CkEnd CK = new CkEnd(5, Map.of(1, 3, 2, 2), Map.of(0, 1, 1, 2));

    static String show(Tables t) { return new TreeMap<>(t.att()) + " " + new TreeMap<>(t.dpt()) + " " + new TreeSet<>(t.committed()); }

    public static void main(String[] args) {
        check("the checkpoint's tables are the starting point", "{1=3, 2=2} {0=1, 1=2} []", () -> show(analysis(List.of(CK))));
        check("END removes a transaction, COMMIT without END stays and is marked", "{2=8} {0=1, 1=2} [2]",
            () -> show(analysis(List.of(CK, new Commit(6, 1), new End(7, 1), new Commit(8, 2)))));
        check("a new transaction and a new dirty page are added", "{3=7} {2=6} []",
            () -> show(analysis(List.of(new CkEnd(5, Map.of(), Map.of()), new Update(6, 3, 2), new Update(7, 3, 2)))));
        check("a page already in the DPT keeps its older recLSN", "{1=3, 2=6} {0=1, 1=2} []",
            () -> show(analysis(List.of(CK, new Update(6, 2, 1)))));
        check("the three redo tests", "false false false true true", () -> {
            Map<Integer, Integer> dpt = Map.of(1, 20);
            return shouldRedo(31, 2, dpt, 0) + " " + shouldRedo(10, 1, dpt, 0) + " " + shouldRedo(22, 1, dpt, 25)
                + " " + shouldRedo(30, 1, dpt, 25) + " " + shouldRedo(20, 1, dpt, 0);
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
