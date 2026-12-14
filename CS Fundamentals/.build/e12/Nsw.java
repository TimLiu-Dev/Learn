import java.util.*;

// Part 3: a navigable small-world graph, i.e. one layer of HNSW. Each new node links both ways to the
// m nearest nodes already in the graph, found by searching the graph itself.
public class Nsw {
    static class NswIndex {
        private final float[][] data;
        private final List<List<Integer>> links = new ArrayList<>();
        long distances = 0;                                      // dot products computed by searches so far

        NswIndex(float[][] data, int m, int efConstruction) {
            this.data = data;
            for (int i = 0; i < data.length; i++) links.add(new ArrayList<>());
            for (int id = 1; id < data.length; id++)
                for (int n : search(data[id], m, efConstruction)) { links.get(id).add(n); links.get(n).add(id); }
            distances = 0;
        }

        // Beam search from node 0: keep the ef best nodes seen, always expand the closest unexpanded one,
        // and stop when the closest one left can't beat the worst of the ef. With ef = 1 it's plain greedy search.
        int[] search(float[] q, int k, int ef) {
            PriorityQueue<Vec.Hit> best = new PriorityQueue<>(Vec.WORST_FIRST);              // at most ef, worst on top
            PriorityQueue<Vec.Hit> frontier = new PriorityQueue<>(Vec.WORST_FIRST.reversed()); // closest on top
            BitSet seen = new BitSet(data.length);
            Vec.Hit start = new Vec.Hit(0, Vec.dot(data[0], q));
            distances++;
            seen.set(0); best.add(start); frontier.add(start);
            while (!frontier.isEmpty()) {
                Vec.Hit c = frontier.poll();
                if (best.size() >= ef && Vec.WORST_FIRST.compare(c, best.peek()) < 0) break;
                for (int n : links.get(c.id())) {
                    if (seen.get(n)) continue;
                    seen.set(n);
                    Vec.Hit h = new Vec.Hit(n, Vec.dot(data[n], q));
                    distances++;
                    if (best.size() < ef || Vec.WORST_FIRST.compare(h, best.peek()) > 0) {
                        frontier.add(h); best.add(h);
                        if (best.size() > ef) best.poll();
                    }
                }
            }
            return best.stream().sorted(Vec.WORST_FIRST.reversed()).limit(k).mapToInt(Vec.Hit::id).toArray();
        }
    }

    public static void main(String[] args) {
        float[][] all = Vec.dataset(50_200, 128, 100, 42);
        float[][] data = Arrays.copyOfRange(all, 0, 50_000);
        List<float[]> queries = Arrays.asList(Arrays.copyOfRange(all, 50_000, 50_200));
        int[] ids = new int[data.length];
        for (int i = 0; i < ids.length; i++) ids[i] = i;
        Vec.Timed exact = Vec.msPerQuery(queries, q -> Vec.topK(data, q, 10, ids));
        System.out.println(Vec.fmt("exact:   %6.3f ms/query  recall@10 1.000  dot products/query 50000", exact.msPerQuery()));

        long t0 = System.nanoTime();
        NswIndex index = new NswIndex(data, 16, 64);             // pgvector's HNSW defaults
        System.out.println(Vec.fmt("built NSW (m=16, efConstruction=64) in %.1f s", (System.nanoTime() - t0) / 1e9));

        int greedyHits = 0;
        for (int i = 0; i < queries.size(); i++) if (index.search(queries.get(i), 1, 1)[0] == exact.results().get(i)[0]) greedyHits++;
        System.out.println(Vec.fmt("greedy (ef=1) finds the true nearest neighbour for %d of %d queries", greedyHits, queries.size()));
        for (int r = 0; r < 3; r++) for (float[] q : queries) index.search(q, 10, 100);   // extra JIT warm-up
        for (int ef : new int[] {10, 20, 50, 100}) {
            Vec.Timed nsw = Vec.msPerQuery(queries, q -> index.search(q, 10, ef));
            index.distances = 0;
            for (float[] q : queries) index.search(q, 10, ef);
            double rec = 0;
            for (int i = 0; i < queries.size(); i++) rec += Vec.recall(nsw.results().get(i), exact.results().get(i));
            System.out.println(Vec.fmt("ef=%3d: %6.3f ms/query  recall@10 %.3f  dot products/query %5d",
                ef, nsw.msPerQuery(), rec / queries.size(), index.distances / queries.size()));
        }
    }
}
