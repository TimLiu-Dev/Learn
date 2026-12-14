import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

public class Spam {
    // ---- The data: 500 generated messages, about 20% spam (copy this part as given) ----
    static final List<String> SPAM = List.of("free", "win", "prize", "cash", "click", "offer", "urgent", "winner", "claim", "credit");
    static final List<String> HAM = List.of("meeting", "lunch", "tomorrow", "thanks", "report", "call", "home", "later", "project", "dinner");
    static final List<String> COMMON = List.of("you", "the", "now", "today", "please", "your", "a", "to", "for", "is");

    record Message(String text, boolean spam) {}

    static List<Message> generate(int count, long seed) {
        Random rnd = new Random(seed);
        List<Message> out = new ArrayList<>();
        for (int m = 0; m < count; m++) {
            boolean spam = rnd.nextDouble() < 0.2;
            int length = 5 + rnd.nextInt(5);
            List<String> words = new ArrayList<>();
            for (int k = 0; k < length; k++) {
                double r = rnd.nextDouble();
                List<String> pool = spam
                    ? (r < 0.45 ? SPAM : r < 0.60 ? HAM : COMMON)
                    : (r < 0.08 ? SPAM : r < 0.58 ? HAM : COMMON);
                words.add(pool.get(rnd.nextInt(pool.size())));
            }
            out.add(new Message(String.join(" ", words), spam));
        }
        return out;
    }
    // ---- end of the given part ----

    static final List<String> VOCAB = new ArrayList<>();
    static { VOCAB.addAll(SPAM); VOCAB.addAll(HAM); VOCAB.addAll(COMMON); }

    // Bag of words: feature j is 1.0 if vocabulary word j appears in the message.
    static double[] featurize(String text) {
        Set<String> words = new HashSet<>(Arrays.asList(text.split(" ")));
        double[] x = new double[VOCAB.size()];
        for (int j = 0; j < x.length; j++) x[j] = words.contains(VOCAB.get(j)) ? 1.0 : 0.0;
        return x;
    }

    static final class Model {
        final double[] w = new double[VOCAB.size()];
        double b = 0;
        double prob(double[] x) {
            double z = b;
            for (int j = 0; j < w.length; j++) z += w[j] * x[j];
            return 1 / (1 + Math.exp(-z));
        }
    }

    // Logistic regression by batch gradient descent on log loss + lambda * sum(w^2).
    static Model train(List<double[]> xs, List<Boolean> ys, double lambda) {
        Model m = new Model();
        for (int step = 0; step < 500; step++) {
            double[] g = new double[VOCAB.size()];
            double gb = 0;
            for (int i = 0; i < xs.size(); i++) {
                double err = m.prob(xs.get(i)) - (ys.get(i) ? 1.0 : 0.0);
                for (int j = 0; j < g.length; j++) g[j] += err * xs.get(i)[j] / xs.size();
                gb += err / xs.size();
            }
            for (int j = 0; j < g.length; j++) m.w[j] -= 0.5 * (g[j] + 2 * lambda * m.w[j]);
            m.b -= 0.5 * gb;
        }
        return m;
    }

    // Confusion counts {tp, fp, fn, tn} at a threshold.
    static int[] confusion(Model m, List<double[]> xs, List<Boolean> ys, double threshold) {
        int[] c = new int[4];
        for (int i = 0; i < xs.size(); i++) {
            boolean predicted = m.prob(xs.get(i)) >= threshold;
            c[predicted ? (ys.get(i) ? 0 : 1) : (ys.get(i) ? 2 : 3)]++;
        }
        return c;
    }

    static double f1(int[] c) { return c[0] == 0 ? 0.0 : 2.0 * c[0] / (2 * c[0] + c[1] + c[2]); }

    static long spamCount(List<Boolean> ys) { return ys.stream().filter(s -> s).count(); }

    public static void main(String[] args) {
        List<Message> data = generate(500, 2026);
        List<double[]> xs = data.stream().map(m -> featurize(m.text())).toList();
        List<Boolean> ys = data.stream().map(Message::spam).toList();
        // The generator's order is already random: split 300 / 100 / 100.
        List<double[]> trX = xs.subList(0, 300), vaX = xs.subList(300, 400), teX = xs.subList(400, 500);
        List<Boolean> trY = ys.subList(0, 300), vaY = ys.subList(300, 400), teY = ys.subList(400, 500);
        System.out.println("spam: train " + spamCount(trY) + "/300, valid " + spamCount(vaY) + "/100, test " + spamCount(teY) + "/100");

        // Choose lambda and threshold on the validation set only.
        double bestF1 = -1, lambda = 0, t = 0;
        for (double l : new double[] {0.0, 0.001, 0.01, 0.1}) {
            Model m = train(trX, trY, l);
            for (double th : new double[] {0.3, 0.5, 0.7}) {
                double score = f1(confusion(m, vaX, vaY, th));
                System.out.println(String.format(Locale.ROOT, "lambda=%-5s threshold=%.1f  valid F1=%.3f", Double.toString(l), th, score));
                if (score > bestF1) { bestF1 = score; lambda = l; t = th; }
            }
        }
        System.out.println("chosen: lambda=" + lambda + " threshold=" + t);

        // Touch the test set once.
        Model model = train(trX, trY, lambda);
        int[] c = confusion(model, teX, teY, t);
        int tp = c[0], fp = c[1], fn = c[2], tn = c[3];
        System.out.println("test confusion matrix      predicted spam  predicted ham");
        System.out.println(String.format(Locale.ROOT, "  actually spam            %3d             %3d", tp, fn));
        System.out.println(String.format(Locale.ROOT, "  actually ham             %3d             %3d", fp, tn));
        System.out.println(String.format(Locale.ROOT, "test precision %.3f  recall %.3f  F1 %.3f  accuracy %.3f",
            (double) tp / (tp + fp), (double) tp / (tp + fn), f1(c), (tp + tn) / 100.0));

        List<Integer> ranked = IntStream.range(0, VOCAB.size()).boxed()
            .sorted(Comparator.comparingDouble(j -> model.w[j])).toList();
        System.out.println("most spammy: " + IntStream.of(ranked.size() - 1, ranked.size() - 2, ranked.size() - 3)
            .mapToObj(k -> String.format(Locale.ROOT, "%s %.2f", VOCAB.get(ranked.get(k)), model.w[ranked.get(k)])).collect(Collectors.joining(", ")));
        System.out.println("most hammy:  " + ranked.subList(0, 3).stream()
            .map(j -> String.format(Locale.ROOT, "%s %.2f", VOCAB.get(j), model.w[j])).collect(Collectors.joining(", ")));
        for (String text : List.of("claim your free prize now", "thanks for lunch today", "urgent call about the project"))
            System.out.println(String.format(Locale.ROOT, "%-30s P(spam)=%.3f", text, model.prob(featurize(text))));
    }
}
