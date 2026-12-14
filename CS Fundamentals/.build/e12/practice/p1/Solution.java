import java.util.*;

public class Practice {
    static double cosine(double[] a, double[] b) {
        double dot = 0, na = 0, nb = 0;
        for (int i = 0; i < a.length; i++) { dot += a[i] * b[i]; na += a[i] * a[i]; nb += b[i] * b[i]; }
        if (na == 0 || nb == 0) throw new IllegalArgumentException("cosine of a zero vector is undefined");
        return dot / (Math.sqrt(na) * Math.sqrt(nb));
    }

    record Hit(int index, double score) {}

    static List<Integer> topK(List<double[]> data, double[] q, int k) {
        Comparator<Hit> worstFirst = Comparator.comparingDouble(Hit::score).thenComparing(Hit::index, Comparator.reverseOrder());
        PriorityQueue<Hit> heap = new PriorityQueue<>(worstFirst);   // never more than k entries
        for (int i = 0; i < data.size(); i++) {
            Hit hit = new Hit(i, cosine(data.get(i), q));
            if (heap.size() < k) heap.add(hit);
            else if (worstFirst.compare(hit, heap.peek()) > 0) { heap.poll(); heap.add(hit); }
        }
        return heap.stream().sorted(worstFirst.reversed()).map(Hit::index).toList();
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
