import java.util.*;

// Part 1: three similarity measures, the curse of dimensionality, and exact k-NN with a heap.
public class Similarity {
    static float cosine(float[] a, float[] b) {
        return Vec.dot(a, b) / ((float) Math.sqrt(Vec.dot(a, a)) * (float) Math.sqrt(Vec.dot(b, b)));
    }

    static float euclid(float[] a, float[] b) {
        float s = 0f;
        for (int i = 0; i < a.length; i++) s += (a[i] - b[i]) * (a[i] - b[i]);
        return (float) Math.sqrt(s);
    }

    public static void main(String[] args) {
        float[] a = {3f, 4f}, b = {4f, 3f}, c = {6f, 8f};          // c: same direction as a, twice as long
        System.out.println(Vec.fmt("a,b: dot=%.2f cos=%.4f dist=%.4f", Vec.dot(a, b), cosine(a, b), euclid(a, b)));
        System.out.println(Vec.fmt("a,c: dot=%.2f cos=%.4f dist=%.4f", Vec.dot(a, c), cosine(a, c), euclid(a, c)));
        float[] ua = Vec.normalize(a), ub = Vec.normalize(b);
        System.out.println(Vec.fmt("unit a,b: dot=%.4f dist^2=%.4f 2-2cos=%.4f",
            Vec.dot(ua, ub), euclid(ua, ub) * euclid(ua, ub), 2 - 2 * Vec.dot(ua, ub)));

        Random rnd = new Random(7);                                // the curse of dimensionality
        for (int d : new int[] {2, 10, 100, 1000}) {
            float[][] points = new float[2000][d];
            for (float[] p : points) for (int j = 0; j < d; j++) p[j] = rnd.nextFloat();
            float[] q = new float[d];
            for (int j = 0; j < d; j++) q[j] = rnd.nextFloat();
            float min = Float.MAX_VALUE, max = 0;
            for (float[] p : points) { float dist = euclid(p, q); min = Math.min(min, dist); max = Math.max(max, dist); }
            System.out.println(Vec.fmt("d=%4d nearest=%.3f farthest=%.3f farthest/nearest=%.2f", d, min, max, max / min));
        }

        float[][] all = Vec.dataset(50_200, 128, 100, 42);
        float[][] data = Arrays.copyOfRange(all, 0, 50_000);
        List<float[]> queries = Arrays.asList(Arrays.copyOfRange(all, 50_000, 50_200));
        int[] ids = new int[data.length];
        for (int i = 0; i < ids.length; i++) ids[i] = i;
        Vec.Timed heap = Vec.msPerQuery(queries, q -> Vec.topK(data, q, 10, ids));
        Vec.Timed sort = Vec.msPerQuery(queries, q -> {
            float[] scores = new float[data.length];
            for (int i = 0; i < data.length; i++) scores[i] = Vec.dot(data[i], q);
            return Arrays.stream(ids).boxed()                      // score everything, sort everything
                .sorted(Comparator.comparingDouble((Integer i) -> scores[i]).reversed()).limit(10).mapToInt(i -> i).toArray();
        });
        boolean same = true;
        for (int i = 0; i < queries.size(); i++) same &= Arrays.equals(heap.results().get(i), sort.results().get(i));
        System.out.println(Vec.fmt("exact top-10 over 50000 x 128: heap %.2f ms/query, full sort %.2f ms/query, same answers: %b",
            heap.msPerQuery(), sort.msPerQuery(), same));
        System.out.println("query 0 -> " + String.join(" ", Arrays.stream(heap.results().get(0)).mapToObj(String::valueOf).toList()));
    }
}
