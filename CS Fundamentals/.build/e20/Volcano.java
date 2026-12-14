import java.util.*;
import java.util.regex.*;

// SQL text -> tokens -> logical plan -> physical operators (open/next/close).
public class Volcano {
    // ---------- data: two tiny in-memory tables ----------
    static final Map<String, List<Map<String, Object>>> TABLES = Map.of(
        "authors", List.of(
            Map.of("id", 1, "name", "Le Guin"), Map.of("id", 2, "name", "Herbert"),
            Map.of("id", 3, "name", "Jemisin")),
        "books", List.of(
            Map.of("id", 10, "title", "Dune", "author_id", 2, "year", 1965),
            Map.of("id", 11, "title", "The Dispossessed", "author_id", 1, "year", 1974),
            Map.of("id", 12, "title", "The Fifth Season", "author_id", 3, "year", 2015),
            Map.of("id", 13, "title", "Lavinia", "author_id", 1, "year", 2008)));

    // ---------- 1. tokens ----------
    static List<String> tokenize(String sql) {
        Matcher m = Pattern.compile("\\s*([A-Za-z_][\\w.]*|\\d+|'[^']*'|<=|>=|[=<>,*])").matcher(sql);
        List<String> out = new ArrayList<>();
        while (m.find()) out.add(m.group(1));
        return out;
    }

    // ---------- 2. logical plan: WHAT to compute ----------
    record Pred(String col, String op, Object value) {}

    sealed interface Logical permits Scan, Filter, Project, Join {}
    record Scan(String table, String alias) implements Logical {}
    record Filter(Pred pred, Logical child) implements Logical {}
    record Project(List<String> cols, Logical child) implements Logical {}
    record Join(Logical left, Logical right, String leftCol, String rightCol) implements Logical {}

    static class Parser {
        private final List<String> t; private int i = 0;
        Parser(List<String> t) { this.t = t; }
        private String next() { return t.get(i++); }
        private void expect(String w) {
            if (!next().equalsIgnoreCase(w)) throw new IllegalStateException("expected " + w + " at token " + (i - 1));
        }
        private boolean peekIs(String w) { return i < t.size() && t.get(i).equalsIgnoreCase(w); }
        private Object literal(String s) { return s.startsWith("'") ? s.substring(1, s.length() - 1) : Integer.parseInt(s); }

        Logical parse() {
            expect("SELECT");
            List<String> cols = new ArrayList<>(List.of(next()));
            while (peekIs(",")) { next(); cols.add(next()); }
            expect("FROM");
            Logical plan = new Scan(next(), next());
            if (peekIs("JOIN")) {
                next(); Scan right = new Scan(next(), next());
                expect("ON"); String l = next(); expect("="); String r = next();
                plan = new Join(plan, right, l, r);
            }
            if (peekIs("WHERE")) {
                do {
                    next();                                   // WHERE, then each AND
                    String col = next(), op = next();         // Java evaluates arguments left to right too,
                    plan = new Filter(new Pred(col, op, literal(next())), plan);   // but named locals read better
                } while (peekIs("AND"));
            }
            return new Project(cols, plan);                   // projection always on top
        }
    }

    static String explain(Logical p, int depth) {
        String pad = "  ".repeat(depth);
        return pad + switch (p) {
            case Scan s -> "Scan " + s.table() + " AS " + s.alias();
            case Filter f -> "Filter " + f.pred().col() + " " + f.pred().op() + " " + f.pred().value() + "\n" + explain(f.child(), depth + 1);
            case Project pr -> "Project " + pr.cols() + "\n" + explain(pr.child(), depth + 1);
            case Join j -> "Join " + j.leftCol() + " = " + j.rightCol() + "\n" + explain(j.left(), depth + 1) + "\n" + explain(j.right(), depth + 1);
        };
    }

    // ---------- 3. physical operators: HOW, one row per next() ----------
    interface Operator { void open(); Map<String, Object> next(); void close(); }

    static class SeqScan implements Operator {
        private final String table, alias;
        private Iterator<Map<String, Object>> it = Collections.emptyIterator();
        int pulled = 0;
        SeqScan(String table, String alias) { this.table = table; this.alias = alias; }
        public void open() { it = TABLES.get(table).iterator(); }
        public Map<String, Object> next() {
            if (!it.hasNext()) return null;
            pulled++;
            Map<String, Object> row = new LinkedHashMap<>();
            it.next().forEach((k, v) -> row.put(alias + "." + k, v));   // qualify names: id -> b.id
            return row;
        }
        public void close() {}
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    static boolean test(Pred p, Map<String, Object> row) {
        int c = ((Comparable) row.get(p.col())).compareTo(p.value());
        return switch (p.op()) {
            case "=" -> c == 0; case "<" -> c < 0; case ">" -> c > 0; case "<=" -> c <= 0; case ">=" -> c >= 0;
            default -> throw new IllegalStateException("bad op " + p.op());
        };
    }

    static class FilterOp implements Operator {
        private final Pred pred; private final Operator child;
        FilterOp(Pred pred, Operator child) { this.pred = pred; this.child = child; }
        public void open() { child.open(); }
        public Map<String, Object> next() {
            while (true) {
                Map<String, Object> row = child.next();
                if (row == null) return null;
                if (test(pred, row)) return row;
            }
        }
        public void close() { child.close(); }
    }

    static class ProjectOp implements Operator {
        private final List<String> cols; private final Operator child;
        ProjectOp(List<String> cols, Operator child) { this.cols = cols; this.child = child; }
        public void open() { child.open(); }
        public Map<String, Object> next() {
            Map<String, Object> row = child.next();
            if (row == null) return null;
            Map<String, Object> out = new LinkedHashMap<>();
            for (String c : cols) out.put(c, row.get(c));
            return out;
        }
        public void close() { child.close(); }
    }

    // Simple nested loop: re-open the inner side for every outer row.
    static class NestedLoopJoinOp implements Operator {
        private final Operator outer, inner; private final String outerCol, innerCol;
        private Map<String, Object> current;
        NestedLoopJoinOp(Operator outer, Operator inner, String outerCol, String innerCol) {
            this.outer = outer; this.inner = inner; this.outerCol = outerCol; this.innerCol = innerCol;
        }
        public void open() { outer.open(); current = null; }
        public Map<String, Object> next() {
            while (true) {
                if (current == null) {
                    current = outer.next();
                    if (current == null) return null;
                    inner.open();
                }
                Map<String, Object> r = inner.next();
                if (r == null) { current = null; continue; }
                if (current.get(outerCol).equals(r.get(innerCol))) {
                    Map<String, Object> joined = new LinkedHashMap<>(current);
                    joined.putAll(r);
                    return joined;
                }
            }
        }
        public void close() { outer.close(); inner.close(); }
    }

    static final List<SeqScan> scans = new ArrayList<>();
    static Operator physical(Logical p) {
        return switch (p) {
            case Scan s -> { SeqScan op = new SeqScan(s.table(), s.alias()); scans.add(op); yield op; }
            case Filter f -> new FilterOp(f.pred(), physical(f.child()));
            case Project pr -> new ProjectOp(pr.cols(), physical(pr.child()));
            case Join j -> new NestedLoopJoinOp(physical(j.left()), physical(j.right()), j.leftCol(), j.rightCol());
        };
    }

    static void run(String sql) {
        System.out.println("SQL: " + sql);
        System.out.println("tokens: " + tokenize(sql));
        Logical logical = new Parser(tokenize(sql)).parse();
        System.out.println(explain(logical, 0));
        scans.clear();
        Operator root = physical(logical);
        root.open();
        for (Map<String, Object> row; (row = root.next()) != null; ) System.out.println("  -> " + row);
        root.close();
        System.out.println("rows pulled from scans: " + scans.stream().map(s -> s.pulled).toList() + "\n");
    }

    public static void main(String[] args) {
        run("SELECT b.title, b.year FROM books b WHERE b.year >= 2000");
        run("SELECT b.title, a.name FROM books b JOIN authors a ON b.author_id = a.id WHERE a.name = 'Le Guin'");
    }
}
