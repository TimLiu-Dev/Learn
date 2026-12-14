import java.util.*;
import java.util.function.Supplier;

// Final: one interface, three modes, one report. Lsh.java, Nsw.java and Vec.java sit next to it.
public class VectorIndex {
    interface Index { int[] search(float[] q, int k); }

    record ExactIndex(float[][] data, int[] ids) implements Index {
        ExactIndex(float[][] data) { this(data, java.util.stream.IntStream.range(0, data.length).toArray()); }
        public int[] search(float[] q, int k) { return Vec.topK(data, q, k, ids); }
    }

    public static void main(String[] args) {
        float[][] all = Vec.dataset(50_200, 128, 100, 42);       // 50,000 indexed + 200 queries, seeded
        float[][] data = Arrays.copyOfRange(all, 0, 50_000);
        List<float[]> queries = Arrays.asList(Arrays.copyOfRange(all, 50_000, 50_200));
        Map<String, Supplier<Index>> modes = new LinkedHashMap<>();
        modes.put("exact", () -> new ExactIndex(data));
        modes.put("lsh", () -> { Lsh.LshIndex lsh = new Lsh.LshIndex(data, 10, 32, 99); return (q, k) -> lsh.search(q, k); });
        modes.put("nsw", () -> { Nsw.NswIndex nsw = new Nsw.NswIndex(data, 16, 64); return (q, k) -> nsw.search(q, k, 50); });
        List<String> wanted = args.length == 0 ? new ArrayList<>(modes.keySet()) : List.of(args);

        List<int[]> truth = Vec.msPerQuery(queries, q -> new ExactIndex(data).search(q, 10)).results();
        System.out.println("mode    build s  ms/query  recall@10");
        for (String name : wanted) {
            long t0 = System.nanoTime();
            Index index = modes.get(name).get();
            double build = (System.nanoTime() - t0) / 1e9;
            Vec.Timed t = Vec.msPerQuery(queries, q -> index.search(q, 10));
            double rec = 0;
            for (int i = 0; i < queries.size(); i++) rec += Vec.recall(t.results().get(i), truth.get(i));
            System.out.println(Vec.fmt("%-6s %8.2f %9.3f %10.3f", name, build, t.msPerQuery(), rec / queries.size()));
        }
    }
}
