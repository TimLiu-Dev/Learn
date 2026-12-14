import java.util.*;

// Part 2: random-hyperplane LSH. Each hyperplane gives one bit, sign(r · v); close vectors agree on most bits.
public class Lsh {
    static class LshIndex {
        private final float[][] data;
        private final float[][][] planes;                        // [table][bit][dimension]
        private final List<Map<Integer, List<Integer>>> buckets = new ArrayList<>();

        LshIndex(float[][] data, int bits, int tables, long seed) {
            this.data = data;
            Random rnd = new Random(seed);
            planes = new float[tables][bits][data[0].length];
            for (float[][] table : planes) for (float[] p : table) for (int j = 0; j < p.length; j++) p[j] = (float) rnd.nextGaussian();
            for (int t = 0; t < tables; t++) buckets.add(new HashMap<>());
            for (int id = 0; id < data.length; id++)
                for (int t = 0; t < tables; t++) buckets.get(t).computeIfAbsent(signature(t, data[id]), s -> new ArrayList<>()).add(id);
        }

        private int signature(int t, float[] v) {
            int sig = 0;
            for (int i = 0; i < planes[t].length; i++) if (Vec.dot(planes[t][i], v) >= 0) sig |= 1 << i;
            return sig;
        }

        // Everything that shares a bucket with q in at least one table.
        int[] candidates(float[] q) {
            BitSet seen = new BitSet(data.length);
            for (int t = 0; t < planes.length; t++) {
                List<Integer> bucket = buckets.get(t).get(signature(t, q));
                if (bucket != null) for (int id : bucket) seen.set(id);
            }
            return seen.stream().toArray();
        }

        int[] search(float[] q, int k) { return Vec.topK(data, q, k, candidates(q)); }   // exact re-rank of the candidates
    }

    public static void main(String[] args) {
        Random rnd = new Random(1);                              // how often does one hyperplane agree?
        float[] w0 = new float[128], u0 = new float[128];
        for (int j = 0; j < 128; j++) u0[j] = (float) rnd.nextGaussian();
        float[] u = Vec.normalize(u0);
        for (int j = 0; j < 128; j++) w0[j] = (float) rnd.nextGaussian();
        float uw = Vec.dot(u, w0);
        float[] wOrth = new float[128];
        for (int j = 0; j < 128; j++) wOrth[j] = w0[j] - uw * u[j];
        float[] w = Vec.normalize(wOrth);                        // w is orthogonal to u
        for (int degrees : new int[] {15, 45, 90, 135}) {
            double theta = degrees * Math.PI / 180;
            float[] v = new float[128];
            for (int j = 0; j < 128; j++) v[j] = (float) (Math.cos(theta) * u[j] + Math.sin(theta) * w[j]);
            int agree = 0;
            for (int i = 0; i < 10_000; i++) {
                float[] r = new float[128];
                for (int j = 0; j < 128; j++) r[j] = (float) rnd.nextGaussian();
                if ((Vec.dot(r, u) >= 0) == (Vec.dot(r, v) >= 0)) agree++;
            }
            System.out.println(Vec.fmt("angle %3d deg: bits agree %.3f of the time, formula 1 - angle/180 = %.3f",
                degrees, agree / 10_000.0, 1 - degrees / 180.0));
        }

        float[][] all = Vec.dataset(50_200, 128, 100, 42);
        float[][] data = Arrays.copyOfRange(all, 0, 50_000);
        List<float[]> queries = Arrays.asList(Arrays.copyOfRange(all, 50_000, 50_200));
        int[] ids = new int[data.length];
        for (int i = 0; i < ids.length; i++) ids[i] = i;
        Vec.Timed exact = Vec.msPerQuery(queries, q -> Vec.topK(data, q, 10, ids));
        System.out.println(Vec.fmt("exact:            %6.2f ms/query  recall@10 1.000", exact.msPerQuery()));
        for (int[] cfg : new int[][] {{8, 1}, {8, 8}, {8, 32}, {10, 32}, {12, 32}, {12, 64}}) {
            long t0 = System.nanoTime();
            LshIndex index = new LshIndex(data, cfg[0], cfg[1], 99);
            double buildMs = (System.nanoTime() - t0) / 1e6;
            Vec.Timed lsh = Vec.msPerQuery(queries, q -> index.search(q, 10));
            double cands = queries.stream().mapToInt(q -> index.candidates(q).length).average().orElse(0);
            double rec = 0;
            for (int i = 0; i < queries.size(); i++) rec += Vec.recall(lsh.results().get(i), exact.results().get(i));
            System.out.println(Vec.fmt("bits=%2d tables=%2d %6.2f ms/query  recall@10 %.3f  candidates %7.0f  build %5.0f ms",
                cfg[0], cfg[1], lsh.msPerQuery(), rec / queries.size(), cands, buildMs));
        }
    }
}
