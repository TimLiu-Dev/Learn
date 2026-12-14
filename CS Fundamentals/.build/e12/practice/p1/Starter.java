import java.util.*;

public class Practice {
    static double cosine(double[] a, double[] b) {
        throw new UnsupportedOperationException("TODO: dot(a, b) / (|a| * |b|), and reject zero-length vectors");
    }

    static List<Integer> topK(List<double[]> data, double[] q, int k) {
        throw new UnsupportedOperationException("TODO: a min-heap of at most k (index, score) pairs");
    }

    // CHECKS
    public static void main(String[] args) {
        check("same direction scores 1 whatever the length", true, () -> Math.abs(cosine(new double[] {3, 4}, new double[] {6, 8}) - 1) < 1e-9);
        check("orthogonal vectors score 0", true, () -> Math.abs(cosine(new double[] {1, 0}, new double[] {0, 5})) < 1e-9);
        check("a zero vector is rejected", "IllegalArgumentException", () -> {
            try { cosine(new double[] {0, 0}, new double[] {1, 1}); return "no exception"; }
            catch (IllegalArgumentException e) { return "IllegalArgumentException"; }
        });
        check("length does not win, direction does", List.of(1, 0),
            () -> topK(List.of(new double[] {10, 9}, new double[] {1, 0.1}, new double[] {0, 1}), new double[] {1, 0}, 2));
        check("ties go to the lower index", List.of(1, 3),
            () -> topK(List.of(new double[] {0, 1}, new double[] {2, 0}, new double[] {-1, 0}, new double[] {5, 0}), new double[] {1, 0}, 2));
        check("k larger than the data returns everything", List.of(0, 1),
            () -> topK(List.of(new double[] {1, 0}, new double[] {0, 1}), new double[] {1, 0}, 10));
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
