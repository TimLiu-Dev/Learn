import java.util.*;

// Two costs of telemetry: label cardinality (metrics) and what sampling throws away (traces).
public class Costs {
    public static void main(String[] args) {
        Random r = new Random(7);
        String[] routes = { "/", "/books", "/books/{id}", "/cart", "/checkout", "/login" };
        int[] statuses = { 200, 200, 200, 200, 201, 400, 404, 500 };
        Set<String> withoutUser = new HashSet<>(), withUser = new HashSet<>();
        for (int i = 0; i < 200_000; i++) {
            String labels = "method=" + (r.nextInt(4) == 0 ? "POST" : "GET") + ",route=" + routes[r.nextInt(routes.length)]
                    + ",status=" + statuses[r.nextInt(statuses.length)];
            withoutUser.add(labels);
            withUser.add(labels + ",user_id=" + r.nextInt(50_000));
        }
        int perHistogram = 11 + 1 + 2;                    // 11 buckets + the +Inf bucket + _sum + _count
        System.out.println("== One latency histogram, 200,000 requests, 50,000 users");
        System.out.printf("labels method, route, status:          %,7d label sets -> %,9d time series%n",
                withoutUser.size(), withoutUser.size() * perHistogram);
        System.out.printf("labels method, route, status, user_id: %,7d label sets -> %,9d time series%n",
                withUser.size(), withUser.size() * perHistogram);

        System.out.println();
        System.out.println("== 100,000 traces: 0.4% contain an error, 1% are slower than 1 s");
        int errors = 0, slow = 0, headKept = 0, headErrors = 0, tailKept = 0, tailErrors = 0;
        for (int i = 0; i < 100_000; i++) {
            long traceId = r.nextLong();
            boolean error = r.nextDouble() < 0.004, isSlow = r.nextDouble() < 0.01;
            int bucket = (int) Math.floorMod(traceId, 100L);     // the same trace id always lands in the same bucket
            if (error) errors++;
            if (isSlow) slow++;
            if (bucket < 5) { headKept++; if (error) headErrors++; }                  // head: 5%, decided at the start
            if (error || isSlow || bucket < 1) { tailKept++; if (error) tailErrors++; } // tail: decided at the end
        }
        System.out.printf("head sampling, 5%% by trace id:           keeps %,6d traces, %3d of %d errors%n", headKept, headErrors, errors);
        System.out.printf("tail sampling, errors + slow + 1%% rest:  keeps %,6d traces, %3d of %d errors%n", tailKept, tailErrors, errors);
    }
}
