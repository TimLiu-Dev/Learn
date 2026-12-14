import java.util.*;

public class Practice {
    static double dist(double[] a, double[] b) {
        double s = 0;
        for (int i = 0; i < a.length; i++) s += (a[i] - b[i]) * (a[i] - b[i]);
        return Math.sqrt(s);
    }

    static int greedy(Map<Integer, List<Integer>> graph, List<double[]> points, int start, double[] q) {
        int current = start;
        while (true) {
            int best = -1;
            for (int n : graph.getOrDefault(current, List.of()))         // first one wins ties
                if (best < 0 || dist(points.get(n), q) < dist(points.get(best), q)) best = n;
            if (best < 0 || dist(points.get(best), q) >= dist(points.get(current), q)) return current;   // a local minimum
            current = best;
        }
    }

    static double recallAtK(List<Integer> found, List<Integer> truth) {
        int hits = 0;
        for (int t : truth) if (found.contains(t)) hits++;
        return (double) hits / truth.size();
    }

    // CHECKS
    static double[] p(double x, double y) { return new double[] {x, y}; }

    public static void main(String[] args) {
        List<double[]> line = List.of(p(0, 0), p(1, 0), p(2, 0), p(3, 0));
        Map<Integer, List<Integer>> path = Map.of(0, List.of(1), 1, List.of(0, 2), 2, List.of(1, 3), 3, List.of(2));
        check("walks all the way to the nearest node", 3, () -> greedy(path, line, 0, p(3.2, 0)));
        check("stops at once when the start is already nearest", 0, () -> greedy(path, line, 0, p(-1, 0)));
        List<double[]> pts = List.of(p(0, 0), p(4, 1), p(0, 3), p(5, 5));
        Map<Integer, List<Integer>> g = Map.of(0, List.of(1, 2), 1, List.of(0), 2, List.of(0, 3), 3, List.of(2));
        check("can get stuck in a local minimum", 1, () -> greedy(g, pts, 0, p(5, 4)));
        check("recall counts how much of the truth was found", true,
            () -> Math.abs(recallAtK(List.of(4, 2, 9), List.of(2, 4, 7)) - 2.0 / 3) < 1e-9);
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
