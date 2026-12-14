import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;

public class Sampling {
    // The model's scores (logits) for the next word after "the cat sat on the".
    static final List<String> WORDS = List.of("mat", "floor", "sofa", "roof", "moon", "banana");
    static final double[] LOGITS = {3.0, 2.2, 1.8, 1.0, -0.5, -2.0};

    // softmax(logits / T): a low temperature sharpens the distribution, a high one flattens it.
    static double[] softmax(double[] logits, double temperature) {
        double max = Double.NEGATIVE_INFINITY;
        for (double l : logits) max = Math.max(max, l);
        double[] e = new double[logits.length];
        double sum = 0;
        for (int i = 0; i < e.length; i++) { e[i] = Math.exp((logits[i] - max) / temperature); sum += e[i]; }
        for (int i = 0; i < e.length; i++) e[i] /= sum;
        return e;
    }

    // Top-p (nucleus): keep the most likely words until their total reaches p, then renormalise.
    static double[] topP(double[] probs, double p) {
        List<Integer> order = new ArrayList<>();
        for (int i = 0; i < probs.length; i++) order.add(i);
        order.sort(Comparator.comparingDouble((Integer i) -> probs[i]).reversed());
        double[] kept = new double[probs.length];
        double total = 0;
        for (int i : order) {
            kept[i] = probs[i];
            total += probs[i];
            if (total >= p) break;
        }
        for (int i = 0; i < kept.length; i++) kept[i] /= total;
        return kept;
    }

    static int sample(double[] probs, Random rnd) {
        double u = rnd.nextDouble(), cumulative = 0;
        for (int i = 0; i < probs.length; i++) {
            cumulative += probs[i];
            if (u < cumulative) return i;
        }
        for (int i = probs.length - 1; ; i--) if (probs[i] > 0) return i;
    }

    static void row(String name, double[] probs) {
        StringBuilder sb = new StringBuilder(String.format(Locale.ROOT, "%-14s", name));
        for (int i = 0; i < probs.length; i++) sb.append(i == 0 ? "" : " ").append(String.format(Locale.ROOT, "%6.3f", probs[i]));
        System.out.println(sb);
    }

    public static void main(String[] args) {
        StringBuilder header = new StringBuilder(String.format(Locale.ROOT, "%-14s", ""));
        for (int i = 0; i < WORDS.size(); i++) header.append(i == 0 ? "" : " ").append(String.format(Locale.ROOT, "%6s", WORDS.get(i)));
        System.out.println(header);
        for (double t : new double[] {0.5, 1.0, 2.0}) row("T=" + t, softmax(LOGITS, t));
        row("T=1.0, p=0.9", topP(softmax(LOGITS, 1.0), 0.9));

        int best = 0;
        for (int i = 1; i < LOGITS.length; i++) if (LOGITS[i] > LOGITS[best]) best = i;
        System.out.println("greedy: " + WORDS.get(best) + " every time");
        Random rnd = new Random(7);
        Map<String, double[]> runs = new LinkedHashMap<>();
        runs.put("T=0.5", softmax(LOGITS, 0.5));
        runs.put("T=1.0", softmax(LOGITS, 1.0));
        runs.put("T=2.0", softmax(LOGITS, 2.0));
        runs.put("T=2.0, p=0.9", topP(softmax(LOGITS, 2.0), 0.9));
        for (var run : runs.entrySet()) {
            List<String> picks = new ArrayList<>();
            for (int s = 0; s < 10; s++) picks.add(WORDS.get(sample(run.getValue(), rnd)));
            System.out.println(String.format(Locale.ROOT, "%-13s", run.getKey()) + String.join(" ", picks));
        }
    }
}
