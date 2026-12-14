import java.util.*;

public class Practice {
    record Edge(String a, String b, double va, double vb) {}    // a.x = b.y, with V(a.x) and V(b.y)

    // Given: every ordering of the tables (L50 backtracking would write this by hand).
    static List<List<String>> orders(List<String> names) {
        if (names.size() <= 1) return List.of(names);
        List<List<String>> out = new ArrayList<>();
        for (String x : names) {
            List<String> rest = new ArrayList<>(names); rest.remove(x);
            for (List<String> p : orders(rest)) { List<String> l = new ArrayList<>(List.of(x)); l.addAll(p); out.add(l); }
        }
        return out;
    }

    // Given: the predicates joining table t to the tables already in the plan.
    static List<Edge> connecting(List<String> seen, String t, List<Edge> edges) {
        return edges.stream().filter(e -> (seen.contains(e.a()) && e.b().equals(t)) || (seen.contains(e.b()) && e.a().equals(t))).toList();
    }

    static double joinEstimate(double left, double right, List<Edge> on) {
        throw new UnsupportedOperationException("TODO: left * right / max(va, vb) for each edge; no edges = cross product");
    }

    // rows: estimated rows of each table AFTER its own WHERE filters
    static double cost(List<String> order, Map<String, Double> rows, List<Edge> edges) {
        throw new UnsupportedOperationException("TODO: sum of the estimated sizes after each join, left to right");
    }

    static List<String> cheapest(Map<String, Double> rows, List<Edge> edges) {
        throw new UnsupportedOperationException("TODO: the order with the lowest cost; ties go to the first one orders() gives");
    }

    // CHECKS
    static Map<String, Double> rows() {
        Map<String, Double> m = new LinkedHashMap<>(); m.put("m", 100.0); m.put("l", 200_000.0); m.put("b", 250.0); return m;
    }
    static final List<Edge> EDGES = List.of(new Edge("l", "m", 10_000, 10_000), new Edge("l", "b", 5_000, 5_000));

    public static void main(String[] args) {
        check("one join predicate divides by the larger distinct count", 2_000.0,
            () -> joinEstimate(100, 200_000, List.of(new Edge("m", "l", 10_000, 2_000))));
        check("no predicate is a cross product", 25_000.0, () -> joinEstimate(100, 250, List.of()));
        check("two predicates divide twice", 100.0, () -> joinEstimate(25_000, 200_000, EDGES));
        check("cost adds up every intermediate result", "2100.0 25100.0",
            () -> cost(List.of("m", "l", "b"), rows(), EDGES) + " " + cost(List.of("m", "b", "l"), rows(), EDGES));
        check("the cheapest order starts small and avoids the cross product", List.of("m", "l", "b"), () -> cheapest(rows(), EDGES));
        check("a very selective books filter changes the answer", Set.of("b", "l"), () -> {
            Map<String, Double> few = rows(); few.put("b", 2.0);
            return new HashSet<>(cheapest(few, EDGES).subList(0, 2));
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
