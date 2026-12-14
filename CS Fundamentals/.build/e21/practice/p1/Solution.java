import java.util.*;

public class Practice {
    enum Mode { S, X }

    static boolean canGrant(Map<Integer, Mode> holders, int tx, Mode mode) {
        for (var e : holders.entrySet()) {
            if (e.getKey() == tx) continue;                            // my own lock never blocks me
            if (mode == Mode.X || e.getValue() == Mode.X) return false;
        }
        return true;
    }

    static List<Integer> findCycle(Map<Integer, Set<Integer>> waitsFor) {
        for (int start : waitsFor.keySet()) {
            List<Integer> c = dfs(waitsFor, start, new ArrayList<>(List.of(start)));
            if (c != null) return c;
        }
        return null;
    }
    static List<Integer> dfs(Map<Integer, Set<Integer>> g, int n, List<Integer> path) {
        for (int m : g.getOrDefault(n, Set.of())) {
            int at = path.indexOf(m);
            if (at >= 0) return new ArrayList<>(path.subList(at, path.size()));   // back to the path: the loop
            List<Integer> next = new ArrayList<>(path); next.add(m);
            List<Integer> c = dfs(g, m, next);
            if (c != null) return c;
        }
        return null;
    }

    static int victim(List<Integer> cycle) { return Collections.max(cycle); }

    // CHECKS
    static Set<Integer> asSet(List<Integer> l) { return l == null ? null : new TreeSet<>(l); }

    public static void main(String[] args) {
        check("shared locks share, exclusive locks don't", "true false false true", () ->
            canGrant(Map.of(1, Mode.S), 2, Mode.S) + " " + canGrant(Map.of(1, Mode.X), 2, Mode.S) + " "
            + canGrant(Map.of(1, Mode.S), 2, Mode.X) + " " + canGrant(Map.of(), 2, Mode.X));
        check("your own lock never blocks you", "true true false", () ->
            canGrant(Map.of(1, Mode.X), 1, Mode.S) + " " + canGrant(Map.of(1, Mode.S), 1, Mode.X) + " "
            + canGrant(Map.of(1, Mode.S, 2, Mode.S), 1, Mode.X));
        check("no cycle means no deadlock", "null null", () ->
            findCycle(Map.of(1, Set.of(2), 2, Set.of(3))) + " " + findCycle(Map.of()));
        check("two transactions waiting for each other", Set.of(1, 2), () -> asSet(findCycle(Map.of(1, Set.of(2), 2, Set.of(1)))));
        check("a longer cycle that doesn't include the first node", Set.of(1, 2, 3), () ->
            asSet(findCycle(Map.of(5, Set.of(1), 1, Set.of(2), 2, Set.of(3), 3, Set.of(1)))));
        check("the youngest transaction is the victim", 7, () -> victim(List.of(3, 7, 4)));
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
