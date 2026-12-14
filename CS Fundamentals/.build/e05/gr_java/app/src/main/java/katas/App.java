package katas;

import java.util.*;
import java.util.function.Consumer;

public class App {
    record Event(String user, String page) { }

    // 1,000,000 page views: pages Zipf-distributed over 50,000, users uniform over 200,000.
    static void clickstream(int n, long seed, Consumer<Event> sink) {
        Random rnd = new Random(seed);
        double[] cdf = new double[50_000];
        double sum = 0;
        for (int r = 1; r <= cdf.length; r++) { sum += 1.0 / r; cdf[r - 1] = sum; }
        for (int t = 0; t < n; t++) {
            int i = Arrays.binarySearch(cdf, rnd.nextDouble() * sum);
            sink.accept(new Event("user-" + rnd.nextInt(200_000), "/page/" + ((i >= 0 ? i : -i - 1) + 1)));
        }
    }

    public static void main(String[] args) {
        HeavyHitters hitters = new HeavyHitters(10);
        Hll users = new Hll(14);
        Map<String, Integer> exactPages = new HashMap<>();
        Set<String> exactUsers = new HashSet<>();
        clickstream(1_000_000, 5, e -> {
            hitters.add(e.page()); users.add(e.user());
            exactPages.merge(e.page(), 1, Integer::sum); exactUsers.add(e.user());
        });
        Set<String> exactTop = new HashSet<>();
        exactPages.entrySet().stream().sorted(Map.Entry.<String, Integer>comparingByValue().reversed()).limit(10)
            .forEach(e -> exactTop.add(e.getKey()));
        System.out.println("top pages (estimate / exact):");
        int recall = 0;
        for (var e : hitters.top()) {
            System.out.println(String.format("  %-10s %6d / %6d", e.getKey(), e.getValue(), exactPages.get(e.getKey())));
            if (exactTop.contains(e.getKey())) recall++;
        }
        System.out.println("top-10 recall: " + recall + " of 10");
        double est = users.estimate();
        System.out.println(String.format("distinct users: %.0f estimated, %d exact, error %+.2f%%", est, exactUsers.size(), 100 * (est - exactUsers.size()) / exactUsers.size()));
    }
}
