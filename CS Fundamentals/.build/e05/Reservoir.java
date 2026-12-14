import java.util.*;
import java.util.stream.IntStream;

// Algorithm R: a uniform sample of k items from a stream whose length you don't know in advance.
public class Reservoir {
    interface Sampler { List<Integer> sample(Iterator<Integer> stream, int k, Random rnd); }

    static List<Integer> reservoir(Iterator<Integer> stream, int k, Random rnd) {
        List<Integer> sample = new ArrayList<>(k);
        for (int i = 0; stream.hasNext(); i++) {              // i = how many items came before this one
            int item = stream.next();
            if (i < k) sample.add(item);                      // the first k fill the reservoir
            else {
                int j = rnd.nextInt(i + 1);                   // 0..i: keep the new item with probability k / (i + 1)
                if (j < k) sample.set(j, item);               // ...evicting a uniformly chosen old one
            }
        }
        return sample;
    }

    // The same with an off-by-one: nextInt(i) instead of nextInt(i + 1).
    static List<Integer> reservoirBuggy(Iterator<Integer> stream, int k, Random rnd) {
        List<Integer> sample = new ArrayList<>(k);
        for (int i = 0; stream.hasNext(); i++) {
            int item = stream.next();
            if (i < k) sample.add(item);
            else { int j = rnd.nextInt(i); if (j < k) sample.set(j, item); }
        }
        return sample;
    }

    static double chiSquare(int[] counts, double expected) {
        double sum = 0;
        for (int c : counts) sum += (c - expected) * (c - expected) / expected;
        return sum;
    }

    public static void main(String[] args) {
        Random rnd = new Random(5);
        int n = 10, k = 3, trials = 30_000;
        Map<String, Sampler> samplers = new LinkedHashMap<>();
        samplers.put("algorithm R", Reservoir::reservoir);
        samplers.put("off-by-one", Reservoir::reservoirBuggy);
        for (var e : samplers.entrySet()) {
            int[] counts = new int[n];
            for (int t = 0; t < trials; t++)
                for (int x : e.getValue().sample(IntStream.range(0, n).iterator(), k, rnd)) counts[x]++;
            double expected = (double) trials * k / n;        // every item should be picked k/n of the time
            System.out.println(e.getKey() + ": " + Arrays.toString(counts));
            System.out.println(String.format("  expected %.0f each, chi-square %.1f (5%% critical value for 9 df: 16.919)", expected, chiSquare(counts, expected)));
        }
    }
}
