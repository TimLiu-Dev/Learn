import java.util.*;
import java.util.function.BiPredicate;

// How many network links can fail before sites A and B lose contact?
// Max flow with capacity 1 per link (both directions) = the most link-disjoint routes = the fewest links to cut.
public class LinkFailures {
    static final List<String> sites = List.of("A", "B", "C", "D", "E", "F", "G", "H");
    static final int[][] links = parse("A-C", "A-D", "A-E", "C-D", "D-E", "C-E", "C-F", "E-H", "B-F", "B-G", "B-H", "F-G", "G-H");

    static int[][] parse(String... ls) {
        int[][] out = new int[ls.length][];
        for (int i = 0; i < ls.length; i++) {
            String[] p = ls[i].split("-");
            out[i] = new int[] {sites.indexOf(p[0]), sites.indexOf(p[1])};
        }
        return out;
    }

    static Set<Integer> reach(int s, BiPredicate<Integer, Integer> open) {
        Set<Integer> seen = new LinkedHashSet<>(List.of(s));
        ArrayDeque<Integer> queue = new ArrayDeque<>(List.of(s));
        while (!queue.isEmpty()) {
            int u = queue.removeFirst();
            for (int v = 0; v < sites.size(); v++) if (open.test(u, v) && seen.add(v)) queue.addLast(v);
        }
        return seen;
    }

    public static void main(String[] args) {
        int n = sites.size(), s = 0, t = 1;
        int[][] cap = new int[n][n];
        for (int[] l : links) { cap[l[0]][l[1]] = 1; cap[l[1]][l[0]] = 1; }   // a two-way link: one unit each way
        int flow = 0;
        while (true) {
            int[] parent = new int[n];
            Arrays.fill(parent, -1);
            parent[s] = s;
            ArrayDeque<Integer> queue = new ArrayDeque<>(List.of(s));
            while (!queue.isEmpty()) {
                int u = queue.removeFirst();
                for (int v = 0; v < n; v++) if (parent[v] == -1 && cap[u][v] > 0) { parent[v] = u; queue.addLast(v); }
            }
            if (parent[t] == -1) break;
            for (int v = t; v != s; ) { int u = parent[v]; cap[u][v]--; cap[v][u]++; v = u; }
            flow++;
        }
        Set<Integer> side = reach(s, (u, v) -> cap[u][v] > 0);
        List<String> cut = new ArrayList<>();
        for (int[] l : links) if (side.contains(l[0]) != side.contains(l[1])) cut.add(sites.get(l[0]) + "-" + sites.get(l[1]));
        System.out.println("link-disjoint routes A to B: " + flow);
        System.out.println("min cut: " + cut);

        // Brute force: the smallest set of failed links that separates A from B.
        int smallest = Integer.MAX_VALUE;
        for (int mask = 0; mask < (1 << links.length); mask++) {
            boolean[][] up = new boolean[n][n];
            for (int i = 0; i < links.length; i++)
                if (((mask >> i) & 1) == 0) { up[links[i][0]][links[i][1]] = true; up[links[i][1]][links[i][0]] = true; }
            if (!reach(s, (u, v) -> up[u][v]).contains(t)) smallest = Math.min(smallest, Integer.bitCount(mask));
        }
        System.out.println("brute force: fewest failures that cut A from B = " + smallest);
    }
}
