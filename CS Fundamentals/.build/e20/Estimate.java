import java.util.*;
import java.util.stream.*;

public class Estimate {
    // ---------- data: members live in cities, every city is in exactly ONE country ----------
    static final Random rnd = new Random(7);
    static final List<Map<String, Integer>> members = IntStream.range(0, 10_000).mapToObj(i -> {
        int city = rnd.nextInt(100); return Map.of("m.id", i, "m.city", city, "m.country", city % 10); }).toList();
    static final List<Map<String, Integer>> books = IntStream.range(0, 5_000)
        .mapToObj(i -> Map.of("b.id", i, "b.genre", rnd.nextInt(20))).toList();
    static final List<Map<String, Integer>> loans = IntStream.range(0, 200_000)
        .mapToObj(i -> Map.of("l.id", i, "l.member_id", rnd.nextInt(10_000), "l.book_id", rnd.nextInt(5_000))).toList();
    static final Map<String, List<Map<String, Integer>>> tables = Map.of("m", members, "b", books, "l", loans);

    // ---------- ANALYZE: the only statistics we keep ----------
    static final Map<String, Integer> rowCount = new TreeMap<>();
    static final Map<String, Integer> distinct = new TreeMap<>();
    static {
        tables.forEach((t, rows) -> {
            rowCount.put(t, rows.size());
            for (String col : rows.get(0).keySet())
                distinct.put(col, (int) rows.stream().map(r -> r.get(col)).distinct().count());
        });
    }

    record Eq(String col, int value) {}                       // col = value
    record JoinOn(String a, String b) {}                      // a = b
    static String alias(String col) { return col.substring(0, col.indexOf('.')); }

    // selectivity of col = v is 1 / V(col): assumes every value is equally common (uniformity)
    static double estimateFilter(String t, List<Eq> preds) {   // AND = multiply (independence)
        double n = rowCount.get(t);
        for (Eq p : preds) if (alias(p.col()).equals(t)) n /= distinct.get(p.col());
        return n;
    }
    static List<Map<String, Integer>> actualFilter(String t, List<Eq> preds) {
        List<Eq> mine = preds.stream().filter(p -> alias(p.col()).equals(t)).toList();
        return tables.get(t).stream().filter(row -> mine.stream().allMatch(p -> row.get(p.col()) == p.value())).toList();
    }

    static List<JoinOn> connecting(Set<String> seen, String t, List<JoinOn> joins) {
        List<JoinOn> on = new ArrayList<>();                    // normalised to (left col, right col)
        for (JoinOn j : joins) {
            if (seen.contains(alias(j.a())) && alias(j.b()).equals(t)) on.add(j);
            else if (seen.contains(alias(j.b())) && alias(j.a()).equals(t)) on.add(new JoinOn(j.b(), j.a()));
        }
        return on;
    }

    // ---------- join order: try every permutation, estimate, keep the cheapest ----------
    static List<Double> estimateOrder(List<String> order, List<Eq> preds, List<JoinOn> joins) {
        double est = estimateFilter(order.get(0), preds);
        Set<String> seen = new HashSet<>(List.of(order.get(0))); List<Double> sizes = new ArrayList<>();
        for (String t : order.subList(1, order.size())) {
            double d = 1;                                       // no predicate at all = cross product
            for (JoinOn j : connecting(seen, t, joins)) d *= Math.max(distinct.get(j.a()), distinct.get(j.b()));
            est = est * estimateFilter(t, preds) / d;
            seen.add(t); sizes.add(est);
        }
        return sizes;                                           // estimated rows after each join
    }

    static List<Integer> runOrder(List<String> order, List<Eq> preds, List<JoinOn> joins) {
        List<Map<String, Integer>> cur = actualFilter(order.get(0), preds);
        Set<String> seen = new HashSet<>(List.of(order.get(0))); List<Integer> sizes = new ArrayList<>();
        for (String t : order.subList(1, order.size())) {
            List<Map<String, Integer>> right = actualFilter(t, preds), next = new ArrayList<>();
            List<JoinOn> on = connecting(seen, t, joins);
            if (on.isEmpty()) {                                 // cross product
                for (var l : cur) for (var r : right) next.add(merge(l, r));
            } else {                                            // hash join on the first key, then any others
                Map<Integer, List<Map<String, Integer>>> table = right.stream().collect(Collectors.groupingBy(r -> r.get(on.get(0).b())));
                for (var l : cur)
                    for (var r : table.getOrDefault(l.get(on.get(0).a()), List.of())) {
                        var row = merge(l, r);
                        if (on.stream().skip(1).allMatch(j -> row.get(j.a()).equals(row.get(j.b())))) next.add(row);
                    }
            }
            cur = next; seen.add(t); sizes.add(cur.size());
        }
        return sizes;
    }
    static Map<String, Integer> merge(Map<String, Integer> a, Map<String, Integer> b) {
        Map<String, Integer> m = new HashMap<>(a); m.putAll(b); return m;
    }

    static <T> List<List<T>> permutations(List<T> xs) {
        if (xs.size() <= 1) return List.of(xs);
        List<List<T>> out = new ArrayList<>();
        for (T x : xs) {
            List<T> rest = new ArrayList<>(xs); rest.remove(x);
            for (List<T> p : permutations(rest)) { List<T> l = new ArrayList<>(List.of(x)); l.addAll(p); out.add(l); }
        }
        return out;
    }

    static int nestedLoop(List<Map<String, Integer>> outer) {
        int n = 0;
        for (var m : outer) for (var l : loans) if (l.get("l.member_id").equals(m.get("m.id"))) n++;
        return n;
    }
    static int hashJoin(List<Map<String, Integer>> outer) {
        Map<Integer, List<Map<String, Integer>>> t = outer.stream().collect(Collectors.groupingBy(m -> m.get("m.id")));
        int n = 0;
        for (var l : loans) n += t.getOrDefault(l.get("l.member_id"), List.of()).size();
        return n;
    }

    public static void main(String[] args) {
        System.out.println("ANALYZE: rows " + rowCount);
        Map<String, Integer> shown = new TreeMap<>(distinct);
        shown.keySet().removeIf(k -> k.endsWith(".id") && !k.equals("m.id"));
        System.out.println("  distinct: " + shown);

        System.out.println("\n1. single-table estimates (rows)");
        Eq city = new Eq("m.city", 7), country = new Eq("m.country", 7), genre = new Eq("b.genre", 3);
        Object[][] cases = { {"m.city = 7", "m", List.of(city)}, {"b.genre = 3", "b", List.of(genre)},
                             {"m.city = 7 AND m.country = 7", "m", List.of(city, country)} };
        for (Object[] c : cases) {
            @SuppressWarnings("unchecked") List<Eq> ps = (List<Eq>) c[2];
            System.out.println(String.format("  %-30s estimate %6.0f   actual %5d", c[0],
                estimateFilter((String) c[1], ps), actualFilter((String) c[1], ps).size()));
        }

        System.out.println("\n2. join order for m JOIN l JOIN b WHERE m.city = 7 AND b.genre = 3");
        List<Eq> preds = List.of(city, genre);
        List<JoinOn> joins = List.of(new JoinOn("l.member_id", "m.id"), new JoinOn("l.book_id", "b.id"));
        List<List<String>> orders = new ArrayList<>(permutations(List.of("m", "l", "b")));
        orders.sort(Comparator.comparingDouble(o -> estimateOrder(o, preds, joins).stream().mapToDouble(d -> d).sum()));
        for (List<String> order : orders) {
            List<Double> est = estimateOrder(order, preds, joins);
            System.out.println(String.format("  %-9s estimated %-18s cost %8.0f   actual %s", String.join(" ", order),
                est.stream().map(d -> String.format("%.0f", d)).toList(),
                est.stream().mapToDouble(d -> d).sum(), runOrder(order, preds, joins)));
        }
        System.out.println("  chosen: " + String.join(" ", orders.get(0)));

        System.out.println("\n3. members(city = 7 AND country = 7) JOIN loans: which algorithm?");
        // SQLite's rule for a query-time index: only build one if the lookup will run more than log N times.
        double logN = Math.log(loans.size()) / Math.log(2);
        List<Map<String, Integer>> outer = actualFilter("m", List.of(city, country));
        double[][] ests = { {estimateFilter("m", List.of(city, country))}, {outer.size()} };
        String[] labels = {"independence estimate", "true count"};
        for (int k = 0; k < 2; k++) {
            double est = ests[k][0];
            boolean hash = est > logN;
            for (int w = 0; w < 2; w++) { if (hash) hashJoin(outer); else nestedLoop(outer); }   // warm-up
            long t0 = System.nanoTime();
            int rows = hash ? hashJoin(outer) : nestedLoop(outer);
            System.out.println(String.format("  %-22s %4.0f rows -> %-11s %5d rows in %6.1f ms", labels[k], est,
                hash ? "hash join" : "nested loop", rows, (System.nanoTime() - t0) / 1e6));
        }
    }
}
