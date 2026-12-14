import java.util.Locale;

public class BaseRate {
    static String pct(double x) { return String.format(Locale.ROOT, "%5.1f%%", 100 * x); }

    static void report(String name, int tp, int fp, int fn, int tn) {
        double accuracy = (double) (tp + tn) / (tp + fp + fn + tn);
        double precision = tp + fp == 0 ? 0 : (double) tp / (tp + fp);
        double recall = tp + fn == 0 ? 0 : (double) tp / (tp + fn);
        double f1 = precision + recall == 0 ? 0 : 2 * precision * recall / (precision + recall);
        System.out.println(name + " TP=" + tp + " FP=" + fp + " FN=" + fn + " TN=" + tn);
        System.out.println("  accuracy " + pct(accuracy) + "  precision " + pct(precision) + "  recall " + pct(recall) + "  F1 " + pct(f1));
    }

    public static void main(String[] args) {
        // 10,000 people, 1% have the disease. The test catches 90% of sick people (recall)
        // and wrongly flags 5% of healthy people (false positive rate).
        int people = 10_000;
        int sick = people / 100;                // 100
        int healthy = people - sick;            // 9,900
        int tp = sick * 90 / 100;               // 90 sick people test positive
        int fp = healthy * 5 / 100;             // 495 healthy people test positive
        report("the test:     ", tp, fp, sick - tp, healthy - fp);
        report("always 'no':  ", 0, 0, sick, healthy);

        // Precision is exactly L48's Bayes question: P(sick | positive)
        double bayes = 0.90 * 0.01 / (0.90 * 0.01 + 0.05 * 0.99);
        System.out.println("Bayes: P(sick | positive) = " + pct(bayes));
    }
}
