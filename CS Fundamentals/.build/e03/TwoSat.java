import java.util.*;

// 2-SAT with strong components. Each talk is a variable: true = morning, false = afternoon.
// A clause "p|q" means p or q; "!" negates. Literal x is vertex 2i, its negation 2i + 1.
public class TwoSat {
    static final List<String> talks = List.of("ann", "bo", "cy", "di");

    static int lit(String s) {
        boolean neg = s.startsWith("!");
        return 2 * talks.indexOf(neg ? s.substring(1) : s) + (neg ? 1 : 0);
    }

    // Kosaraju on vertices 0..n-1; comp ids come out sinks first, as in Scc.java.
    static List<List<Integer>> adj, rev;
    static boolean[] seen;
    static List<Integer> post;
    static int[] comp;
    static int count;

    static void dfs1(int v) { seen[v] = true; for (int w : rev.get(v)) if (!seen[w]) dfs1(w); post.add(v); }
    static void dfs2(int v) { comp[v] = count; for (int w : adj.get(v)) if (comp[w] == -1) dfs2(w); }

    static int[] components(int n) {
        rev = new ArrayList<>();
        for (int v = 0; v < n; v++) rev.add(new ArrayList<>());
        for (int v = 0; v < n; v++) for (int w : adj.get(v)) rev.get(w).add(v);
        seen = new boolean[n];
        post = new ArrayList<>();
        for (int v = 0; v < n; v++) if (!seen[v]) dfs1(v);
        comp = new int[n];
        Arrays.fill(comp, -1);
        count = 0;
        for (int v : post.reversed()) if (comp[v] == -1) { dfs2(v); count++; }
        return comp;
    }

    static boolean[] solve(List<String> clauses) {
        int n = 2 * talks.size();
        adj = new ArrayList<>();
        for (int v = 0; v < n; v++) adj.add(new ArrayList<>());
        for (String c : clauses) {
            String[] pq = c.split("\\|");
            int p = lit(pq[0]), q = lit(pq[1]);
            adj.get(p ^ 1).add(q);     // not p implies q
            adj.get(q ^ 1).add(p);     // not q implies p
        }
        int[] comp = components(n);
        boolean[] a = new boolean[talks.size()];
        for (int i = 0; i < talks.size(); i++) {
            if (comp[2 * i] == comp[2 * i + 1]) return null;   // x and !x in one component
            // Take x true when its component is found first: nearer the sinks, later in topological order.
            a[i] = comp[2 * i] < comp[2 * i + 1];
        }
        return a;
    }

    static boolean satisfies(boolean[] a, List<String> clauses) {
        for (String c : clauses) {
            boolean any = false;
            for (String s : c.split("\\|")) {
                boolean neg = s.startsWith("!");
                if (a[talks.indexOf(neg ? s.substring(1) : s)] != neg) any = true;
            }
            if (!any) return false;
        }
        return true;
    }

    static boolean bruteForce(List<String> clauses) {
        for (int mask = 0; mask < (1 << talks.size()); mask++) {
            boolean[] a = new boolean[talks.size()];
            for (int i = 0; i < a.length; i++) a[i] = ((mask >> i) & 1) == 1;
            if (satisfies(a, clauses)) return true;
        }
        return false;
    }

    static void report(String name, List<String> clauses) {
        boolean[] a = solve(clauses);
        String shown = "unsatisfiable";
        if (a != null) {
            StringJoiner j = new StringJoiner(", ");
            for (int i = 0; i < a.length; i++) j.add(talks.get(i) + "=" + (a[i] ? "am" : "pm"));
            shown = j.toString();
        }
        boolean ok = a == null ? !bruteForce(clauses) : satisfies(a, clauses);
        System.out.println(name + ": " + shown + "  (checked: " + ok + ")");
    }

    public static void main(String[] args) {
        List<String> week = List.of("ann|bo", "!ann|!bo", "bo|cy", "cy|di", "!cy|!di", "!bo|di");
        report("week 1", week);
        List<String> week2 = new ArrayList<>(week);
        week2.addAll(List.of("bo|di", "!bo|!di"));   // now Bo and Di must differ too
        report("week 2", week2);
    }
}
