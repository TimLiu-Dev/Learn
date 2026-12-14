import java.util.*;

public class Practice {
    record Row(Integer key, String tag) {}
    record Pair(String left, String right) { public String toString() { return "(" + left + ", " + right + ")"; } }

    static final List<Integer> buildSizes = new ArrayList<>();   // given: records what you build on, for the checks

    static Map<Integer, List<Row>> build(List<Row> rows) {
        buildSizes.add(rows.size());                              // keep this line
        Map<Integer, List<Row>> table = new HashMap<>();
        for (Row r : rows) {
            if (r.key() == null) continue;                        // NULL never equals anything: HashMap would store it!
            table.computeIfAbsent(r.key(), k -> new ArrayList<>()).add(r);
        }
        return table;
    }

    static List<Pair> hashJoin(List<Row> left, List<Row> right) {
        List<Pair> out = new ArrayList<>();
        if (left.size() <= right.size()) {
            Map<Integer, List<Row>> table = build(left);
            for (Row r : right)
                if (r.key() != null) for (Row l : table.getOrDefault(r.key(), List.of())) out.add(new Pair(l.tag(), r.tag()));
        } else {
            Map<Integer, List<Row>> table = build(right);
            for (Row l : left)
                if (l.key() != null) for (Row r : table.getOrDefault(l.key(), List.of())) out.add(new Pair(l.tag(), r.tag()));
        }
        return out;
    }

    // CHECKS
    static List<Row> rows(String prefix, Integer... keys) {
        List<Row> l = new ArrayList<>(); for (int i = 0; i < keys.length; i++) l.add(new Row(keys[i], prefix + i)); return l;
    }
    static String sorted(List<Pair> ps) { return ps.stream().map(Pair::toString).sorted().toList().toString(); }
    static List<Pair> nestedLoop(List<Row> left, List<Row> right) {
        List<Pair> out = new ArrayList<>();
        for (Row l : left) for (Row r : right) if (l.key() != null && l.key().equals(r.key())) out.add(new Pair(l.tag(), r.tag()));
        return out;
    }

    public static void main(String[] args) {
        check("build groups every row under its key", "[r0, r2] [1, 2, 3]", () -> {
            Map<Integer, List<Row>> t = build(rows("r", 1, 2, 1, 3));
            return t.get(1).stream().map(Row::tag).toList() + " " + new TreeSet<>(t.keySet());
        });
        check("duplicate keys on both sides give every combination", "[(a0, b0), (a0, b1), (a1, b0), (a1, b1)]",
            () -> sorted(hashJoin(rows("a", 7, 7), rows("b", 7, 7, 8))));
        check("a null key never matches, not even another null", "[] [5]",
            () -> sorted(hashJoin(rows("a", null, 1), rows("b", null, 2))) + " " + build(rows("r", null, 5)).keySet());
        check("it builds on the smaller input and keeps left-right order", "[2] [(big1, small0), (big3, small1)]", () -> {
            buildSizes.clear();
            String got = sorted(hashJoin(rows("big", 1, 2, 3, 4, 5), rows("small", 2, 4)));
            return buildSizes + " " + got;
        });
        check("same answer as a nested loop on random data", true, () -> {
            Random rnd = new Random(15445);
            for (int k = 0; k < 20; k++) {
                List<Row> l = new ArrayList<>(), r = new ArrayList<>();
                int nl = rnd.nextInt(30), nr = rnd.nextInt(30);
                for (int i = 0; i < nl; i++) l.add(new Row(rnd.nextInt(10) == 0 ? null : rnd.nextInt(8), "l" + i));
                for (int i = 0; i < nr; i++) r.add(new Row(rnd.nextInt(10) == 0 ? null : rnd.nextInt(8), "r" + i));
                if (!sorted(nestedLoop(l, r)).equals(sorted(hashJoin(l, r)))) return false;
            }
            return true;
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
