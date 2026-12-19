import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

public class VcToSetCover {
    // The reduction: vertex cover (G, k) -> set cover. The universe is G's edges; vertex v becomes
    // the set of edges touching v. A choice of k sets covers every edge exactly when those k vertices do.
    static List<Set<Integer>> reduce(int n, List<int[]> edges) {
        List<Set<Integer>> sets = new ArrayList<>();
        for (int v = 0; v < n; v++) {
            Set<Integer> s = new HashSet<>();
            for (int e = 0; e < edges.size(); e++) if (edges.get(e)[0] == v || edges.get(e)[1] == v) s.add(e);
            sets.add(s);
        }
        return sets;
    }

    static int smallestSetCover(int universe, List<Set<Integer>> sets) {    // a bitmask of chosen sets
        int best = -1;
        for (int m = 0; m < (1 << sets.size()); m++) {
            Set<Integer> covered = new HashSet<>();
            for (int i = 0; i < sets.size(); i++) if ((m >> i & 1) == 1) covered.addAll(sets.get(i));
            if (covered.size() == universe && (best == -1 || Integer.bitCount(m) < Integer.bitCount(best))) best = m;
        }
        return best;
    }

    static boolean isVertexCover(List<int[]> edges, int s) {
        for (int[] e : edges) if ((s >> e[0] & 1) == 0 && (s >> e[1] & 1) == 0) return false;
        return true;
    }

    static int smallestVertexCover(int n, List<int[]> edges) {
        int best = -1;
        for (int s = 0; s < (1 << n); s++)
            if (isVertexCover(edges, s) && (best == -1 || Integer.bitCount(s) < Integer.bitCount(best))) best = s;
        return best;
    }

    public static void main(String[] args) {
        Random rnd = new Random(35);
        int sameSize = 0, mapsBack = 0;
        for (int t = 0; t < 200; t++) {
            int n = 8;
            List<int[]> edges = new ArrayList<>();
            for (int u = 0; u < n; u++) for (int v = u + 1; v < n; v++) if (rnd.nextInt(100) < 35) edges.add(new int[] {u, v});
            List<Set<Integer>> sets = reduce(n, edges);
            int chosen = smallestSetCover(edges.size(), sets);
            if (t == 0) System.out.println("first graph: " + n + " vertices, " + edges.size() + " edges -> " + sets.size() + " sets over a universe of " + edges.size() + " edges");
            if (Integer.bitCount(chosen) == Integer.bitCount(smallestVertexCover(n, edges))) sameSize++;
            if (isVertexCover(edges, chosen)) mapsBack++;                     // set i chosen -> vertex i chosen
        }
        System.out.println("200 random graphs: smallest set cover = smallest vertex cover in " + sameSize);
        System.out.println("chosen sets, read as vertices, form a vertex cover in " + mapsBack);
    }
}
