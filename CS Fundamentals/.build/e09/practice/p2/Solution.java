import java.util.Locale;
import java.util.Objects;

public class Practice {
    record Confusion(int tp, int fp, int fn, int tn) {
        double precision() { return tp + fp == 0 ? 0.0 : (double) tp / (tp + fp); }
        double recall() { return tp + fn == 0 ? 0.0 : (double) tp / (tp + fn); }
        double f1() {
            double p = precision(), r = recall();
            return p + r == 0 ? 0.0 : 2 * p * r / (p + r);
        }
    }

    static Confusion confusion(double[] scores, boolean[] labels, double threshold) {
        int tp = 0, fp = 0, fn = 0, tn = 0;
        for (int i = 0; i < scores.length; i++) {
            boolean predicted = scores[i] >= threshold;
            if (predicted && labels[i]) tp++;
            else if (predicted) fp++;
            else if (labels[i]) fn++;
            else tn++;
        }
        return new Confusion(tp, fp, fn, tn);
    }

    // CHECKS
    static String f(double x) { return String.format(Locale.ROOT, "%.4f", x); }

    public static void main(String[] args) {
        Confusion test = new Confusion(90, 495, 10, 9405);
        check("the 1 percent disease test has low precision", "0.1538 0.9000 0.2628", () -> f(test.precision()) + " " + f(test.recall()) + " " + f(test.f1()));
        Confusion never = new Confusion(0, 0, 100, 9900);
        check("predicting nothing gives zeros, not NaN", "0.0000 0.0000 0.0000", () -> f(never.precision()) + " " + f(never.recall()) + " " + f(never.f1()));
        check("a score equal to the threshold counts as positive", new Confusion(1, 2, 1, 0),
            () -> confusion(new double[] {0.9, 0.5, 0.2, 0.7}, new boolean[] {true, false, true, false}, 0.5));
        double[] scores = {0.95, 0.8, 0.65, 0.5, 0.35, 0.2, 0.05};
        boolean[] labels = {true, true, false, true, false, false, true};
        check("raising the threshold never adds positive predictions", "6 5 4 2 1", () -> {
            StringBuilder sb = new StringBuilder();
            for (double t : new double[] {0.1, 0.3, 0.5, 0.7, 0.9}) { Confusion c = confusion(scores, labels, t); sb.append(c.tp() + c.fp()).append(' '); }
            return sb.toString().trim();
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
