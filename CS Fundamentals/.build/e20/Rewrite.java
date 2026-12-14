import java.util.*;
import java.util.stream.*;

public class Rewrite {
    // ---------- data: wide-ish rows, as real tables have ----------
    static final Random rnd = new Random(3);
    static final Map<String, List<Map<String, Object>>> TABLES = Map.of(
        "members", IntStream.range(0, 10_000).mapToObj(i -> Map.<String, Object>of("id", i, "name", "member" + i,
            "city", rnd.nextInt(100), "email", "m" + i + "@example.com", "joined", 2000 + rnd.nextInt(26))).toList(),
        "loans", IntStream.range(0, 200_000).mapToObj(i -> Map.<String, Object>of("id", i, "member_id", rnd.nextInt(10_000),
            "book_id", rnd.nextInt(5_000), "loaned", 20_000 + rnd.nextInt(600), "returned", rnd.nextInt(2))).toList());

    // ---------- the logical plan from Part 1 ----------
    record Pred(String col, Object value) {}                          // col = value
    sealed interface Plan permits Scan, Filter, Project, Join {}
    record Scan(String table, String alias) implements Plan {}
    record Filter(Pred pred, Plan child) implements Plan {}
    record Project(List<String> cols, Plan child) implements Plan {}
    record Join(Plan left, Plan right, String leftCol, String rightCol) implements Plan {}

    static Set<String> aliases(Plan p) {
        return switch (p) {
            case Scan s -> Set.of(s.alias());
            case Filter f -> aliases(f.child());
            case Project pr -> aliases(pr.child());
            case Join j -> { Set<String> s = new HashSet<>(aliases(j.left())); s.addAll(aliases(j.right())); yield s; }
        };
    }
    static String alias(String col) { return col.substring(0, col.indexOf('.')); }

    // ---------- rule 1: predicate pushdown. Filter above a Join moves to the side that owns its column ----------
    static Plan pushDown(Plan p) {
        return switch (p) {
            case Filter f -> {
                Plan c = pushDown(f.child());
                if (c instanceof Join j) {
                    String a = alias(f.pred().col());
                    if (aliases(j.left()).contains(a)) yield new Join(pushDown(new Filter(f.pred(), j.left())), j.right(), j.leftCol(), j.rightCol());
                    if (aliases(j.right()).contains(a)) yield new Join(j.left(), pushDown(new Filter(f.pred(), j.right())), j.leftCol(), j.rightCol());
                }
                yield new Filter(f.pred(), c);
            }
            case Project pr -> new Project(pr.cols(), pushDown(pr.child()));
            case Join j -> new Join(pushDown(j.left()), pushDown(j.right()), j.leftCol(), j.rightCol());
            case Scan s -> s;
        };
    }

    // ---------- rule 2: projection pruning. Each scan keeps only the columns someone above it uses ----------
    static Set<String> used(Plan p) {
        Set<String> s = new HashSet<>();
        switch (p) {
            case Scan sc -> { }
            case Filter f -> { s.addAll(used(f.child())); s.add(f.pred().col()); }
            case Project pr -> { s.addAll(used(pr.child())); s.addAll(pr.cols()); }
            case Join j -> { s.addAll(used(j.left())); s.addAll(used(j.right())); s.add(j.leftCol()); s.add(j.rightCol()); }
        }
        return s;
    }
    static Plan prune(Plan p, Set<String> needed) {
        return switch (p) {
            case Scan s -> new Project(needed.stream().filter(c -> alias(c).equals(s.alias())).sorted().toList(), s);
            case Filter f -> new Filter(f.pred(), prune(f.child(), needed));
            case Project pr -> new Project(pr.cols(), prune(pr.child(), needed));
            case Join j -> new Join(prune(j.left(), needed), prune(j.right(), needed), j.leftCol(), j.rightCol());
        };
    }

    static String explain(Plan p, int d) {
        return "  ".repeat(d) + switch (p) {
            case Scan s -> "Scan " + s.table() + " AS " + s.alias();
            case Filter f -> "Filter " + f.pred().col() + " = " + f.pred().value() + "\n" + explain(f.child(), d + 1);
            case Project pr -> "Project " + pr.cols() + "\n" + explain(pr.child(), d + 1);
            case Join j -> "Join " + j.leftCol() + " = " + j.rightCol() + "\n" + explain(j.left(), d + 1) + "\n" + explain(j.right(), d + 1);
        };
    }

    // ---------- a materialising executor that counts what flows into joins ----------
    static long joinRowsIn, joinValuesIn, joinRowsOut;
    static List<Map<String, Object>> exec(Plan p) {
        return switch (p) {
            case Scan s -> TABLES.get(s.table()).stream().map(r -> {
                Map<String, Object> q = new HashMap<>(); r.forEach((k, v) -> q.put(s.alias() + "." + k, v)); return q; }).toList();
            case Filter f -> exec(f.child()).stream().filter(r -> f.pred().value().equals(r.get(f.pred().col()))).toList();
            case Project pr -> exec(pr.child()).stream().map(r -> {
                Map<String, Object> q = new HashMap<>(); for (String c : pr.cols()) q.put(c, r.get(c)); return q; }).toList();
            case Join j -> {
                var l = exec(j.left()); var r = exec(j.right());
                joinRowsIn += l.size() + r.size();
                joinValuesIn += l.stream().mapToInt(Map::size).sum() + r.stream().mapToInt(Map::size).sum();
                Map<Object, List<Map<String, Object>>> table = r.stream().collect(Collectors.groupingBy(x -> x.get(j.rightCol())));
                List<Map<String, Object>> out = new ArrayList<>();                 // hash join
                for (var a : l) for (var b : table.getOrDefault(a.get(j.leftCol()), List.of())) {
                    Map<String, Object> m = new HashMap<>(a); m.putAll(b); out.add(m);
                }
                joinRowsOut += out.size();
                yield out;
            }
        };
    }

    static List<Map<String, Object>> report(String title, Plan plan) {
        joinRowsIn = joinValuesIn = joinRowsOut = 0;
        var rows = exec(plan);
        System.out.println(title + "\n" + explain(plan, 0));
        System.out.println(String.format("  join read %,d rows (%,d values), produced %,d rows; result %,d rows%n",
            joinRowsIn, joinValuesIn, joinRowsOut, rows.size()));
        return rows;
    }

    public static void main(String[] args) {
        // SELECT m.name, l.loaned FROM loans l JOIN members m ON l.member_id = m.id
        //  WHERE m.city = 7 AND l.returned = 0           (as Part 1's parser builds it)
        Plan naive = new Project(List.of("m.name", "l.loaned"),
            new Filter(new Pred("l.returned", 0), new Filter(new Pred("m.city", 7),
                new Join(new Scan("loans", "l"), new Scan("members", "m"), "l.member_id", "m.id"))));
        var before = report("BEFORE", naive);
        var after = report("AFTER pushdown + pruning", prune(pushDown(naive), used(naive)));
        System.out.println("same result: " + new HashSet<>(before).equals(new HashSet<>(after)));
    }
}
