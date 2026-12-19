import java.util.List;
import java.util.Locale;
import java.util.Objects;

public class Practice {
    static double dot(double[] a, double[] b) {
        if (a.length != b.length) throw new IllegalArgumentException("sizes differ: " + a.length + " vs " + b.length);
        double sum = 0;
        for (int i = 0; i < a.length; i++) sum += a[i] * b[i];
        return sum;
    }

    static double norm(double[] a) { return Math.sqrt(dot(a, a)); }

    static double cosine(double[] a, double[] b) {
        double na = norm(a), nb = norm(b);
        if (na == 0.0 || nb == 0.0) return 0.0;                 // no direction, so no angle
        return dot(a, b) / (na * nb);
    }

    // Index of the document pointing in the direction closest to the query's.
    static int mostSimilar(double[] query, List<double[]> docs) {
        int best = 0;
        for (int i = 1; i < docs.size(); i++) if (cosine(query, docs.get(i)) > cosine(query, docs.get(best))) best = i;
        return best;
    }

    // CHECKS
    static String f(double x) { return String.format(Locale.ROOT, "%.4f", x); }

    public static void main(String[] args) {
        double[] a = {3, 4};
        check("dot multiplies matching entries and adds them up", "24.0000", () -> f(dot(a, new double[] {4, 3})));
        check("different sizes are rejected", "IllegalArgumentException", () -> {
            try { dot(new double[] {1, 2}, new double[] {1, 2, 3}); return "no exception"; }
            catch (IllegalArgumentException e) { return "IllegalArgumentException"; } });
        check("cosine measures the angle only", "0.9600 1.0000 -1.0000", () ->
            f(cosine(a, new double[] {4, 3})) + " " + f(cosine(a, new double[] {30, 40})) + " " + f(cosine(a, new double[] {-3, -4})));
        check("a zero vector gives 0 not NaN", "0.0000 0.0000", () -> f(cosine(new double[] {0, 0}, a)) + " " + f(cosine(a, new double[] {0, 0})));
        List<double[]> docs = List.of(new double[] {0, 8, 2, 30}, new double[] {3, 3, 0, 0}, new double[] {0, 5, 40, 0});
        check("the best match is the closest direction, not the longest document", "1 2", () ->
            mostSimilar(new double[] {1, 1, 0, 0}, docs) + " " + mostSimilar(new double[] {0, 0, 1, 0}, docs));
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
