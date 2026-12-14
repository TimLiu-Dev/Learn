import java.util.*;

public class Practice {
    static int[][] edges;
    static int[] job, holder;

    // Find an augmenting path from person p: true if p ends up with a job.
    static boolean tryAssign(int p, boolean[] tried) {
        for (int[] e : edges) {
            if (e[0] != p || tried[e[1]]) continue;
            int j = e[1];
            tried[j] = true;                           // each job at most once per search
            if (holder[j] == -1 || tryAssign(holder[j], tried)) {
                holder[j] = p;                         // flip the path: p takes j, the old holder moved on
                job[p] = j;
                return true;
            }
        }
        return false;
    }

    // job[p] for each person p, or -1. Edges are {person, job}.
    static int[] maxMatching(int left, int right, int[][] es) {
        edges = es;
        job = new int[left];
        holder = new int[right];
        Arrays.fill(job, -1);
        Arrays.fill(holder, -1);
        for (int p = 0; p < left; p++) tryAssign(p, new boolean[right]);
        return job;
    }

    // CHECKS
    static int brute(int p, int left, int[][] edges, Set<Integer> used) {   // the oracle: try every choice
        if (p == left) return 0;
        int best = brute(p + 1, left, edges, used);
        for (int[] e : edges)
            if (e[0] == p && !used.contains(e[1])) {
                Set<Integer> more = new HashSet<>(used);
                more.add(e[1]);
                best = Math.max(best, 1 + brute(p + 1, left, edges, more));
            }
        return best;
    }

    public static void main(String[] args) {
        check("no edges, no matches", "[-1, -1]", () -> Arrays.toString(maxMatching(2, 2, new int[0][])));
        check("Ben's only job forces Ana, Chen and Dee to move", "[1, 0, 2, 3]",
            () -> Arrays.toString(maxMatching(4, 4, new int[][] {{0, 0}, {0, 1}, {1, 0}, {2, 1}, {2, 2}, {3, 2}, {3, 3}})));
        check("two people, one job", 1L, () -> Arrays.stream(maxMatching(2, 1, new int[][] {{0, 0}, {1, 0}})).filter(j -> j == 0).count());
        check("largest possible on 200 random graphs", "all 200 agree", () -> {
            Random rnd = new Random(3);
            for (int t = 0; t < 200; t++) {
                int left = 1 + rnd.nextInt(5), right = 1 + rnd.nextInt(5);
                Set<List<Integer>> set = new LinkedHashSet<>();
                int m = rnd.nextInt(10);
                for (int i = 0; i < m; i++) set.add(List.of(rnd.nextInt(left), rnd.nextInt(right)));
                int[][] edges = set.stream().map(l -> new int[] {l.get(0), l.get(1)}).toArray(int[][]::new);
                int[] job = maxMatching(left, right, edges);
                Set<Integer> given = new HashSet<>();
                for (int p = 0; p < left; p++) {
                    if (job[p] == -1) continue;
                    if (!set.contains(List.of(p, job[p]))) return "graph " + t + ": " + p + " can't do " + job[p];
                    if (!given.add(job[p])) return "graph " + t + ": job " + job[p] + " given twice";
                }
                int best = brute(0, left, edges, Set.of());
                if (given.size() != best) return "graph " + t + ": matched " + given.size() + " but " + best + " is possible";
            }
            return "all 200 agree";
        });
    }

    interface Check { Object get() throws Exception; }

    static void check(String name, Object expected, Check actual) {
        try {
            Object got = actual.get();
            System.out.println(Objects.equals(expected, got) ? "PASS " + name : "FAIL " + name + ": expected <" + expected + "> but was <" + got + ">");
        } catch (Exception e) {
            System.out.println("FAIL " + name + ": threw " + e);
        }
    }
    // END CHECKS
}
