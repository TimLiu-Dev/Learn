// Evidence-based forecasting: replay your own estimating history on a new plan, many times.
import java.util.Arrays;
import java.util.List;
import java.util.Random;

public class Forecast {
    record Done(String task, double estimateH, double actualH) {}
    record Slice(String name, double estimateH) {}

    // An illustrative record, not real data: keep your own (estimate before you start, actual after).
    static final List<Done> HISTORY = List.of(
        new Done("router", 3.0, 4.5), new Done("JSON + validation", 2.0, 2.0), new Done("SQLite stores", 4.0, 6.5),
        new Done("contract tests", 2.0, 1.5), new Done("lend race fix", 2.0, 5.0), new Done("cache", 3.0, 3.5),
        new Done("rate limiter", 2.0, 1.5), new Done("access log", 1.5, 2.0), new Done("shutdown", 1.0, 2.5),
        new Done("load test", 3.0, 4.0));

    // The next piece of work, sliced so that each slice ships on its own.
    static final List<Slice> PLAN = List.of(
        new Slice("generate project + wiring", 2.0), new Slice("GET /books/{id}", 2.0), new Slice("POST /loans", 3.0),
        new Slice("Problem Details", 1.0), new Slice("@SpringBootTest", 2.0), new Slice("compare + write-up", 2.0));

    static double percentile(double[] sorted, double p) {          // nearest rank
        return sorted[(int) Math.ceil(p * sorted.length) - 1];
    }

    public static void main(String[] args) {
        double[] ratios = HISTORY.stream().mapToDouble(d -> d.actualH() / d.estimateH()).sorted().toArray();
        double naive = PLAN.stream().mapToDouble(Slice::estimateH).sum();
        Random rng = new Random(42);
        double[] runs = new double[10_000];
        for (int r = 0; r < runs.length; r++) {
            double total = 0;
            for (Slice s : PLAN) total += s.estimateH() * ratios[rng.nextInt(ratios.length)];
            runs[r] = total;
        }
        Arrays.sort(runs);
        System.out.println("plan: %d slices, %.1f h if every estimate is right".formatted(PLAN.size(), naive));
        System.out.println("history: %d tasks, actual/estimate from %.2fx to %.2fx".formatted(HISTORY.size(), ratios[0], ratios[ratios.length - 1]));
        System.out.println("simulated " + runs.length + " runs of the plan:");
        for (double p : new double[] {0.5, 0.8, 0.9})
            System.out.println("  %2d%% of runs finish within %.1f h".formatted((int) (p * 100), percentile(runs, p)));
    }
}
