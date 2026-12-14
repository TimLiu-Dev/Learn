import java.util.*;

public class Practice {
    record Txn(int id, long start, Long commit, Set<String> reads, Set<String> writes) {}   // commit null = still running

    static boolean concurrent(Txn a, Txn b) {
        throw new UnsupportedOperationException("TODO: different, and each started before the other committed (null = never yet)");
    }

    static boolean rw(Txn a, Txn b) {
        throw new UnsupportedOperationException("TODO: concurrent, and a read something b writes");
    }

    static List<Integer> pivots(List<Txn> txs) {
        throw new UnsupportedOperationException("TODO: ids with an incoming AND an outgoing rw edge");
    }

    // CHECKS
    static final Txn ALICE = new Txn(1, 1, 3L, Set.of("alice", "bob"), Set.of("alice"));
    static final Txn BOB = new Txn(2, 1, 4L, Set.of("alice", "bob"), Set.of("bob"));

    public static void main(String[] args) {
        check("overlapping lifetimes are concurrent", "true false false false", () ->
            concurrent(new Txn(1, 1, 5L, Set.of(), Set.of()), new Txn(2, 3, null, Set.of(), Set.of())) + " "
            + concurrent(new Txn(1, 1, 2L, Set.of(), Set.of()), new Txn(2, 3, null, Set.of(), Set.of())) + " "
            + concurrent(new Txn(1, 1, 3L, Set.of(), Set.of()), new Txn(2, 3, 9L, Set.of(), Set.of())) + " "
            + concurrent(ALICE, ALICE));
        check("the doctors make a two-way rw cycle", "true true [1, 2]", () -> rw(ALICE, BOB) + " " + rw(BOB, ALICE) + " " + pivots(List.of(ALICE, BOB)));
        check("one after the other is not a conflict", List.of(), () ->
            pivots(List.of(ALICE, new Txn(2, 3, 6L, BOB.reads(), BOB.writes()))));
        check("disjoint transactions have no edges", List.of(), () ->
            pivots(List.of(new Txn(1, 1, 3L, Set.of("x"), Set.of("x")), new Txn(2, 1, 4L, Set.of("y"), Set.of("y")))));
        check("in a chain of three only the middle one is the pivot", List.of(2), () -> pivots(List.of(
            new Txn(1, 1, null, Set.of("x"), Set.of()), new Txn(2, 1, null, Set.of("y"), Set.of("x")), new Txn(3, 1, 2L, Set.of(), Set.of("y")))));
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
