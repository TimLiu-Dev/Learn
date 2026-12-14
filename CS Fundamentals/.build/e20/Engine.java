import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.regex.*;
import java.util.stream.*;

public class Engine {
    // ===== 0. data: three CSV files, written once with a seed =====
    static void writeCsvs(Path dir) throws IOException {
        Random rnd = new Random(2026);
        String[] countries = {"Norway", "Nigeria", "Japan", "Chile", "Canada", "India", "Italy", "Kenya"};
        String[] genres = {"poetry", "fantasy", "history", "crime", "science"};
        try (PrintWriter w = new PrintWriter(Files.newBufferedWriter(dir.resolve("authors.csv")))) {
            w.println("id,name,country");
            for (int i = 1; i <= 200; i++) w.println(i + ",author" + i + "," + countries[rnd.nextInt(countries.length)]);
        }
        try (PrintWriter w = new PrintWriter(Files.newBufferedWriter(dir.resolve("books.csv")))) {
            w.println("id,title,author_id,genre,year");
            for (int i = 1; i <= 5_000; i++)
                w.println(i + ",book" + i + "," + (1 + rnd.nextInt(200)) + "," + genres[rnd.nextInt(genres.length)] + "," + (1990 + rnd.nextInt(36)));
        }
        try (PrintWriter w = new PrintWriter(Files.newBufferedWriter(dir.resolve("loans.csv")))) {
            w.println("id,book_id,year");
            for (int i = 1; i <= 50_000; i++) w.println(i + "," + (1 + rnd.nextInt(5_000)) + "," + (2015 + rnd.nextInt(12)));
        }
    }

    static List<Map<String, Object>> loadCsv(Path file) throws IOException {
        List<String> lines = Files.readAllLines(file);
        String[] header = lines.get(0).split(",");
        List<Map<String, Object>> rows = new ArrayList<>();
        for (String line : lines.subList(1, lines.size())) {
            String[] v = line.split(",");
            Map<String, Object> row = new LinkedHashMap<>();
            for (int i = 0; i < header.length; i++) row.put(header[i], v[i].matches("-?\\d+") ? (Object) Integer.parseInt(v[i]) : v[i]);
            rows.add(row);
        }
        return rows;
    }

    // ===== 1. parse: SELECT cols FROM t a [JOIN t a ON x = y]... [WHERE col op literal [AND ...]] =====
    record Pred(String col, String op, Object value) {}
    record JoinOn(String a, String b) {}
    record Query(List<String> cols, Map<String, String> tables, List<JoinOn> joins, List<Pred> preds) {}

    static Query parse(String sql) {
        Matcher m = Pattern.compile("\\s*([A-Za-z_][\\w.]*|\\d+|'[^']*'|<=|>=|[=<>,])").matcher(sql);
        List<String> t = new ArrayList<>(); while (m.find()) t.add(m.group(1));
        int[] i = {0};
        java.util.function.Supplier<String> next = () -> t.get(i[0]++);
        java.util.function.Predicate<String> peekIs = w -> i[0] < t.size() && t.get(i[0]).equalsIgnoreCase(w);
        java.util.function.Consumer<String> expect = w -> {
            if (!next.get().equalsIgnoreCase(w)) throw new IllegalStateException("expected " + w + " at token " + (i[0] - 1)); };
        expect.accept("SELECT");
        List<String> cols = new ArrayList<>(List.of(next.get()));
        while (peekIs.test(",")) { next.get(); cols.add(next.get()); }
        expect.accept("FROM");
        Map<String, String> tables = new LinkedHashMap<>(); List<JoinOn> joins = new ArrayList<>(); List<Pred> preds = new ArrayList<>();
        String name = next.get(); tables.put(next.get(), name);                       // alias -> table name
        while (peekIs.test("JOIN")) {
            next.get(); String tn = next.get(); tables.put(next.get(), tn);
            expect.accept("ON"); String a = next.get(); expect.accept("="); joins.add(new JoinOn(a, next.get()));
        }
        if (peekIs.test("WHERE")) do {
            next.get(); String c = next.get(), op = next.get(), v = next.get();
            preds.add(new Pred(c, op, v.startsWith("'") ? v.substring(1, v.length() - 1) : (Object) Integer.parseInt(v)));
        } while (peekIs.test("AND"));
        if (i[0] != t.size()) throw new IllegalStateException("unexpected '" + t.get(i[0]) + "'");
        return new Query(cols, tables, joins, preds);
    }

    // ===== 2. statistics and estimates =====
    static class Stats {
        final int count; final Map<String, Integer> distinct = new HashMap<>();
        final Map<String, Integer> min = new HashMap<>(), max = new HashMap<>();
        Stats(List<Map<String, Object>> rows) {
            count = rows.size();
            for (String c : rows.get(0).keySet()) {
                distinct.put(c, (int) rows.stream().map(r -> r.get(c)).distinct().count());
                if (rows.get(0).get(c) instanceof Integer) {
                    IntSummaryStatistics s = rows.stream().mapToInt(r -> (Integer) r.get(c)).summaryStatistics();
                    min.put(c, s.getMin()); max.put(c, s.getMax());
                }
            }
        }
    }
    static String alias(String col) { return col.substring(0, col.indexOf('.')); }
    static String bare(String col) { return col.substring(col.indexOf('.') + 1); }

    static double selectivity(Pred p, Stats s) {
        String c = bare(p.col());
        if (p.op().equals("=")) return 1.0 / s.distinct.get(c);                       // uniformity
        if (!s.min.containsKey(c)) return 1.0 / 3;                                     // strings: a plain guess
        double lo = s.min.get(c), hi = s.max.get(c), v = (Integer) p.value(), width = hi - lo + 1;
        double f = switch (p.op()) {                                                   // values spread evenly
            case "<" -> (v - lo) / width; case "<=" -> (v - lo + 1) / width;
            case ">" -> (hi - v) / width; default -> (hi - v + 1) / width;
        };
        return Math.max(0, Math.min(1, f));
    }

    record Planned(List<String> order, List<Double> est) {}

    static List<JoinOn> connecting(Query q, List<String> seen, String t) {   // normalised to (seen col, new col)
        List<JoinOn> on = new ArrayList<>();
        for (JoinOn j : q.joins()) {
            if (seen.contains(alias(j.a())) && alias(j.b()).equals(t)) on.add(j);
            else if (seen.contains(alias(j.b())) && alias(j.a()).equals(t)) on.add(new JoinOn(j.b(), j.a()));
        }
        return on;
    }

    static Planned plan(Query q, Map<String, Stats> stats) {
        java.util.function.Function<String, Double> filtered = a -> {
            double n = stats.get(a).count;
            for (Pred p : q.preds()) if (alias(p.col()).equals(a)) n *= selectivity(p, stats.get(a));
            return n;
        };
        java.util.function.Function<List<String>, List<Double>> estimate = order -> {
            List<Double> sizes = new ArrayList<>(List.of(filtered.apply(order.get(0))));
            for (int k = 1; k < order.size(); k++) {
                double d = 1;
                for (JoinOn j : connecting(q, order.subList(0, k), order.get(k)))
                    d *= Math.max(stats.get(alias(j.a())).distinct.get(bare(j.a())), stats.get(alias(j.b())).distinct.get(bare(j.b())));
                sizes.add(sizes.get(sizes.size() - 1) * filtered.apply(order.get(k)) / d);
            }
            return sizes;
        };
        List<String> best = null; double bestCost = Double.MAX_VALUE;
        for (List<String> order : perms(new ArrayList<>(q.tables().keySet()))) {        // cost = rows produced
            double cost = estimate.apply(order).stream().mapToDouble(x -> x).sum();
            if (cost < bestCost) { bestCost = cost; best = order; }
        }
        return new Planned(best, estimate.apply(best));
    }
    static List<List<String>> perms(List<String> xs) {
        if (xs.size() <= 1) return List.of(xs);
        List<List<String>> out = new ArrayList<>();
        for (String x : xs) {
            List<String> rest = new ArrayList<>(xs); rest.remove(x);
            for (List<String> p : perms(rest)) { List<String> l = new ArrayList<>(List.of(x)); l.addAll(p); out.add(l); }
        }
        return out;
    }

    // ===== 3. execute: Volcano operators =====
    interface Op { void open(); Map<String, Object> next(); void close(); }

    @SuppressWarnings({"unchecked", "rawtypes"})
    static boolean test(Pred p, Map<String, Object> row) {
        int c = ((Comparable) row.get(p.col())).compareTo(p.value());
        return switch (p.op()) { case "=" -> c == 0; case "<" -> c < 0; case ">" -> c > 0; case "<=" -> c <= 0; default -> c >= 0; };
    }
    static Map<String, Object> merge(Map<String, Object> a, Map<String, Object> b) {
        Map<String, Object> m = new LinkedHashMap<>(a); m.putAll(b); return m;
    }

    static class ScanFilter implements Op {
        final List<Map<String, Object>> rows; final String alias; final List<Pred> preds; int i;
        ScanFilter(List<Map<String, Object>> rows, String alias, List<Pred> preds) { this.rows = rows; this.alias = alias; this.preds = preds; }
        public void open() { i = 0; }
        public Map<String, Object> next() {                                             // pushed-down filters
            while (i < rows.size()) {
                Map<String, Object> row = new LinkedHashMap<>();
                rows.get(i++).forEach((k, v) -> row.put(alias + "." + k, v));
                if (preds.stream().allMatch(p -> test(p, row))) return row;
            }
            return null;
        }
        public void close() {}
    }

    static class HashJoin implements Op {
        final Op probe, build; final String probeCol, buildCol; final List<JoinOn> extra;
        final Map<Object, List<Map<String, Object>>> table = new HashMap<>();
        final ArrayDeque<Map<String, Object>> pending = new ArrayDeque<>();
        HashJoin(Op probe, Op build, String probeCol, String buildCol, List<JoinOn> extra) {
            this.probe = probe; this.build = build; this.probeCol = probeCol; this.buildCol = buildCol; this.extra = extra;
        }
        public void open() {                                                            // pipeline breaker: build it all
            build.open();
            for (Map<String, Object> r; (r = build.next()) != null; ) table.computeIfAbsent(r.get(buildCol), k -> new ArrayList<>()).add(r);
            build.close(); probe.open();
        }
        public Map<String, Object> next() {
            while (pending.isEmpty()) {
                Map<String, Object> p = probe.next();
                if (p == null) return null;
                for (Map<String, Object> b : table.getOrDefault(p.get(probeCol), List.of())) {
                    Map<String, Object> row = merge(p, b);
                    if (extra.stream().allMatch(j -> Objects.equals(row.get(j.a()), row.get(j.b())))) pending.addLast(row);
                }
            }
            return pending.removeFirst();
        }
        public void close() { probe.close(); }
    }

    static class CrossJoin implements Op {
        final Op left; final List<Map<String, Object>> right; Map<String, Object> cur; int j;
        CrossJoin(Op left, List<Map<String, Object>> right) { this.left = left; this.right = right; }
        public void open() { left.open(); cur = null; }
        public Map<String, Object> next() {
            while (true) {
                if (cur == null || j == right.size()) { cur = left.next(); if (cur == null) return null; j = 0; }
                if (j < right.size()) return merge(cur, right.get(j++));
            }
        }
        public void close() { left.close(); }
    }

    static Op build(Query q, Planned p, Map<String, List<Map<String, Object>>> data) {
        java.util.function.Function<String, ScanFilter> scan = a ->
            new ScanFilter(data.get(a), a, q.preds().stream().filter(x -> alias(x.col()).equals(a)).toList());
        Op op = scan.apply(p.order().get(0));
        for (int k = 1; k < p.order().size(); k++) {
            String t = p.order().get(k);
            List<JoinOn> on = connecting(q, p.order().subList(0, k), t);
            if (on.isEmpty()) {
                ScanFilter s = scan.apply(t); s.open(); List<Map<String, Object>> right = new ArrayList<>();
                for (Map<String, Object> r; (r = s.next()) != null; ) right.add(r);
                op = new CrossJoin(op, right);
            } else op = new HashJoin(op, scan.apply(t), on.get(0).a(), on.get(0).b(), on.subList(1, on.size()));
        }
        return op;
    }

    static String explain(Query q, Planned p) {
        StringBuilder sb = new StringBuilder();
        for (int k = 0; k < p.order().size(); k++) {
            String a = p.order().get(k);
            String where = q.preds().stream().filter(x -> alias(x.col()).equals(a))
                .map(x -> x.col() + " " + x.op() + " " + x.value()).collect(Collectors.joining(" AND "));
            String head;
            if (k == 0) head = "SCAN " + a + " (" + q.tables().get(a) + ")";
            else {
                List<String> seen = p.order().subList(0, k);
                List<JoinOn> on = q.joins().stream().filter(j -> (alias(j.a()).equals(a) || alias(j.b()).equals(a))
                    && (seen.contains(alias(j.a())) || seen.contains(alias(j.b())))).toList();
                head = on.isEmpty() ? "CROSS JOIN " + a + " (" + q.tables().get(a) + ")"
                    : "HASH JOIN " + a + " (" + q.tables().get(a) + ") ON " + on.stream().map(j -> j.a() + " = " + j.b()).collect(Collectors.joining(" AND "));
            }
            if (k > 0) sb.append("\n");
            sb.append(String.format("  %d. est %5.0f  %s", k + 1, p.est().get(k), head + (where.isEmpty() ? "" : " WHERE " + where)));
        }
        return sb.toString();
    }

    // ===== 4. the oracle: the same CSVs and query through /usr/bin/sqlite3 =====
    static List<String> sqlite(Path dir, Query q, Map<String, List<Map<String, Object>>> data, String sql) throws Exception {
        StringBuilder script = new StringBuilder();
        for (var e : data.entrySet()) {
            String name = q.tables().get(e.getKey());
            String cols = e.getValue().get(0).entrySet().stream()
                .map(c -> c.getKey() + (c.getValue() instanceof Integer ? " INTEGER" : " TEXT")).collect(Collectors.joining(", "));
            script.append("CREATE TABLE ").append(name).append(" (").append(cols).append(");\n");
            script.append(".import --csv --skip 1 ").append(dir.resolve(name + ".csv")).append(' ').append(name).append('\n');
        }
        script.append(".mode list\n").append(sql).append(";\n");
        Process proc = new ProcessBuilder("/usr/bin/sqlite3", ":memory:").redirectErrorStream(true).start();
        try (Writer w = new OutputStreamWriter(proc.getOutputStream())) { w.write(script.toString()); }
        List<String> out = new BufferedReader(new InputStreamReader(proc.getInputStream())).lines().toList();
        proc.waitFor();
        return out;
    }

    public static void main(String[] args) throws Exception {
        Path dir = Files.createTempDirectory("e20");
        writeCsvs(dir);
        Map<String, List<Map<String, Object>>> all = new HashMap<>();
        for (String t : List.of("authors", "books", "loans")) all.put(t, loadCsv(dir.resolve(t + ".csv")));
        Map<String, Stats> stats = new HashMap<>();
        all.forEach((t, rows) -> stats.put(t, new Stats(rows)));
        List<String> queries = List.of(
            "SELECT b.title, b.year FROM books b WHERE b.genre = 'poetry' AND b.year >= 2024",
            "SELECT b.title, a.name FROM books b JOIN authors a ON b.author_id = a.id WHERE a.country = 'Norway' AND b.year < 1992",
            "SELECT a.name, l.id FROM loans l JOIN books b ON l.book_id = b.id JOIN authors a ON b.author_id = a.id WHERE a.country = 'Kenya' AND b.genre = 'poetry' AND l.year = 2026",
            "SELECT l.id, b.title FROM loans l JOIN books b ON l.book_id = b.id WHERE b.year > 2024 AND l.year < 2016",
            "SELECT a.name, b.title, l.year FROM authors a JOIN books b ON a.id = b.author_id JOIN loans l ON l.book_id = b.id WHERE b.id = 4242");
        int agreed = 0;
        for (int n = 0; n < queries.size(); n++) {
            String sql = queries.get(n);
            Query q = parse(sql);
            Map<String, List<Map<String, Object>>> data = new LinkedHashMap<>();
            Map<String, Stats> qStats = new HashMap<>();
            q.tables().forEach((a, t) -> { data.put(a, all.get(t)); qStats.put(a, stats.get(t)); });
            Planned p = plan(q, qStats);
            Op root = build(q, p, data);
            List<String> rows = new ArrayList<>();
            root.open();
            for (Map<String, Object> r; (r = root.next()) != null; ) {
                Map<String, Object> row = r;
                rows.add(q.cols().stream().map(c -> String.valueOf(row.get(c))).collect(Collectors.joining("|")));
            }
            root.close();
            List<String> oracle = sqlite(dir, q, data, sql);
            boolean same = rows.stream().sorted().toList().equals(oracle.stream().sorted().toList());
            if (same) agreed++;
            System.out.println("Q" + (n + 1) + ": " + sql + "\n" + explain(q, p));
            System.out.println("  -> " + rows.size() + " rows, first: " + rows.stream().sorted().limit(2).toList());
            System.out.println("  sqlite3: " + oracle.size() + " rows, " + (same ? "same rows" : "DIFFERENT") + "; its plan:");
            sqlite(dir, q, data, "EXPLAIN QUERY PLAN " + sql).stream().skip(1).forEach(l -> System.out.println("    " + l));
            System.out.println();
        }
        System.out.println(agreed + "/" + queries.size() + " queries agree with sqlite3");
        try (Stream<Path> files = Files.walk(dir)) { files.sorted(Comparator.reverseOrder()).forEach(f -> f.toFile().delete()); }
    }
}
