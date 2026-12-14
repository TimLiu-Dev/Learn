import java.util.Arrays;
import java.util.Locale;
import java.util.Objects;

public class Practice {
    // softmax(logits / T), computed safely.
    static double[] softmax(double[] logits, double temperature) {
        throw new UnsupportedOperationException("TODO: exp((logit - max) / T), then divide by the sum");
    }

    // Nucleus (top-p) filtering: the smallest set of most likely tokens whose total is at least p.
    static double[] topP(double[] probs, double p) {
        throw new UnsupportedOperationException("TODO: keep until the running total reaches p, renormalise");
    }

    // CHECKS
    static String fmt(double[] a) {
        StringBuilder sb = new StringBuilder();
        for (double x : a) sb.append(sb.length() == 0 ? "" : " ").append(String.format(Locale.ROOT, "%.4f", x));
        return sb.toString();
    }

    public static void main(String[] args) {
        double[] logits = {2, 1, 0};
        check("softmax at T = 1 matches the formula", "0.6652 0.2447 0.0900", () -> fmt(softmax(logits, 1.0)));
        check("a lower temperature sharpens, a higher one flattens", "true true", () -> (softmax(logits, 0.5)[0] > 0.8) + " " + (softmax(logits, 5.0)[0] < 0.45));
        check("huge logits do not overflow", "0.7311 0.2689", () -> fmt(softmax(new double[] {1000, 999}, 1.0)));
        check("top-p keeps the token that crosses p", "0.1579 0.5263 0.0000 0.3158", () -> fmt(topP(new double[] {0.15, 0.5, 0.05, 0.3}, 0.85)));
        check("top-p with p = 1 keeps everything", "0.1000 0.2000 0.7000", () -> fmt(topP(new double[] {0.1, 0.2, 0.7}, 1.0)));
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
