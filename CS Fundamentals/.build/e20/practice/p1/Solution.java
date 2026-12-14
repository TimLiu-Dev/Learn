import java.util.*;
import java.util.function.IntPredicate;

public class Practice {
    interface Operator {
        void open();
        Integer next();           // one row, or null when there are no more
        void close();
    }

    // Given: a scan over a list that counts how many rows were pulled from it.
    static class ListScan implements Operator {
        private final List<Integer> rows; private int i = 0;
        int pulled = 0; boolean closed = false;
        ListScan(List<Integer> rows) { this.rows = rows; }
        public void open() { i = 0; closed = false; }
        public Integer next() { if (i < rows.size()) { pulled++; return rows.get(i++); } return null; }
        public void close() { closed = true; }
    }

    static class Filter implements Operator {
        private final Operator child; private final IntPredicate keep;
        Filter(Operator child, IntPredicate keep) { this.child = child; this.keep = keep; }
        public void open() { child.open(); }
        public Integer next() {
            while (true) {
                Integer row = child.next();
                if (row == null) return null;             // child ran out: so do we
                if (keep.test(row)) return row;
            }
        }
        public void close() { child.close(); }
    }

    static class Limit implements Operator {
        private final Operator child; private final int n; private int given;
        Limit(Operator child, int n) { this.child = child; this.n = n; }
        public void open() { child.open(); given = 0; }
        public Integer next() {
            if (given >= n) return null;                  // check BEFORE pulling: no wasted work
            Integer row = child.next();
            if (row == null) return null;
            given++;
            return row;
        }
        public void close() { child.close(); }
    }

    // Given: drive any plan from the top, like a database's executor.
    static List<Integer> collect(Operator op) {
        op.open();
        List<Integer> out = new ArrayList<>();
        for (Integer r; (r = op.next()) != null; ) out.add(r);
        op.close();
        return out;
    }

    // CHECKS
    static List<Integer> range(int a, int b) { List<Integer> l = new ArrayList<>(); for (int i = a; i <= b; i++) l.add(i); return l; }

    public static void main(String[] args) {
        check("filter keeps only the rows that pass", List.of(2, 4, 6), () -> collect(new Filter(new ListScan(range(1, 6)), x -> x % 2 == 0)));
        check("filter with no matches gives no rows", List.of(), () -> collect(new Filter(new ListScan(List.of(1, 3, 5)), x -> x > 10)));
        check("limit returns the first n rows", List.of(1, 2, 3), () -> collect(new Limit(new ListScan(range(1, 10)), 3)));
        check("LIMIT larger than the input", List.of(1, 2), () -> collect(new Limit(new ListScan(List.of(1, 2)), 5)));
        check("limit stops pulling once it has enough", "[2, 4] pulled 4", () -> {
            ListScan scan = new ListScan(range(1, 100));
            return collect(new Limit(new Filter(scan, x -> x % 2 == 0), 2)) + " pulled " + scan.pulled;
        });
        check("limit 0 does no work at all", "[] pulled 0", () -> {
            ListScan scan = new ListScan(range(1, 100));
            return collect(new Limit(scan, 0)) + " pulled " + scan.pulled;
        });
        check("a plan can be run twice and close reaches the scan", "[6, 7] [6, 7] closed true", () -> {
            ListScan scan = new ListScan(range(1, 10));
            Operator plan = new Limit(new Filter(scan, x -> x > 5), 2);
            return collect(plan) + " " + collect(plan) + " closed " + scan.closed;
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
