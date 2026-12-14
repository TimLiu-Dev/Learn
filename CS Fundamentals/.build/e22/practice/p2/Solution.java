import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

public class Practice {
    static double bm25(int tf, int df, int docs, int length, double avgLength, double k1, double b) {
        double idf = Math.log(1 + (docs - df + 0.5) / (df + 0.5));
        double lengthNorm = (1 - b) + b * length / avgLength;
        return idf * tf / (k1 * lengthNorm + tf);
    }

    static double dcg(List<Integer> gains, int k) {
        double sum = 0;
        for (int i = 0; i < Math.min(k, gains.size()); i++) sum += gains.get(i) / (Math.log(i + 2.0) / Math.log(2.0));
        return sum;
    }

    static double ndcg(List<Integer> gains, List<Integer> allJudged, int k) {
        double ideal = dcg(allJudged.stream().sorted(Comparator.reverseOrder()).toList(), k);
        return ideal == 0 ? 0 : dcg(gains, k) / ideal;
    }

    // CHECKS
    public static void main(String[] args) {
        check("a word in an average-length fable scores as worked out by hand", "1.5452",
            () -> String.format(Locale.ROOT, "%.4f", bm25(2, 26, 313, 80, 80.0, 1.2, 0.75)));
        check("repeating a word saturates below the idf", true, () -> {
            double big = bm25(1_000_000, 26, 313, 80, 80.0, 1.2, 0.75);
            double first = bm25(2, 26, 313, 80, 80.0, 1.2, 0.75) - bm25(1, 26, 313, 80, 80.0, 1.2, 0.75);
            double later = bm25(9, 26, 313, 80, 80.0, 1.2, 0.75) - bm25(8, 26, 313, 80, 80.0, 1.2, 0.75);
            return big < 2.4723 && big > 2.47 && first > later;
        });
        check("the same tf counts for less in a longer document", true,
            () -> bm25(3, 26, 313, 40, 80.0, 1.2, 0.75) > bm25(3, 26, 313, 160, 80.0, 1.2, 0.75)
                && bm25(3, 26, 313, 40, 80.0, 1.2, 0.0) == bm25(3, 26, 313, 160, 80.0, 1.2, 0.0));
        check("the perfect ranking has nDCG 1", "1.0000",
            () -> String.format(Locale.ROOT, "%.4f", ndcg(List.of(2, 1, 0, 0), List.of(1, 2), 10)));
        check("the one relevant fable at rank 2 gives 1 over log2 of 3", "0.6309",
            () -> String.format(Locale.ROOT, "%.4f", ndcg(List.of(0, 2, 0), List.of(2), 10)));
        check("only the first k ranks count, and no relevant fable gives 0", "0.0000 0.0000",
            () -> String.format(Locale.ROOT, "%.4f %.4f", ndcg(List.of(0, 0, 2), List.of(2), 2), ndcg(List.of(0, 0), List.of(), 10)));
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
