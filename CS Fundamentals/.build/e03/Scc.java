import java.util.*;

// Strong components with Kosaraju–Sharir, on a module dependency graph.
// An edge a -> b means "a depends on b".
public class Scc {
    static final Map<String, List<String>> deps = new LinkedHashMap<>();
    static {
        deps.put("app", List.of("ui", "billing"));
        deps.put("ui", List.of("core", "theme"));
        deps.put("theme", List.of("ui"));                 // cycle: ui <-> theme
        deps.put("billing", List.of("payments"));
        deps.put("payments", List.of("ledger"));
        deps.put("ledger", List.of("billing", "core"));   // cycle: billing -> payments -> ledger -> billing
        deps.put("core", List.of("util"));
        deps.put("util", List.of());
    }

    static Map<String, List<String>> rev;
    static Set<String> seen = new HashSet<>();
    static List<String> post = new ArrayList<>();

    static void dfs1(String v) {                 // pass 1 helper: DFS on the reverse graph
        seen.add(v);
        for (String w : rev.get(v)) if (!seen.contains(w)) dfs1(w);
        post.add(v);                             // v finishes: postorder
    }

    static void dfs2(Map<String, List<String>> g, String v, List<String> comp) {   // pass 2 helper
        seen.add(v);
        comp.add(v);
        for (String w : g.get(v)) if (!seen.contains(w)) dfs2(g, w, comp);
    }

    static List<List<String>> strongComponents(Map<String, List<String>> g) {
        // The reverse graph: every edge flipped.
        rev = new LinkedHashMap<>();
        for (String v : g.keySet()) rev.put(v, new ArrayList<>());
        for (var e : g.entrySet()) for (String w : e.getValue()) rev.get(w).add(e.getKey());

        // Pass 1: DFS on the reverse graph, recording each vertex when it finishes (postorder).
        seen.clear();
        post.clear();
        for (String v : g.keySet()) if (!seen.contains(v)) dfs1(v);

        // Pass 2: DFS on the original graph, starting points in reverse postorder.
        // Each DFS tree is exactly one strong component.
        seen.clear();
        List<List<String>> comps = new ArrayList<>();
        for (String v : post.reversed()) {
            if (seen.contains(v)) continue;
            List<String> comp = new ArrayList<>();
            dfs2(g, v, comp);
            comps.add(comp);
        }
        return comps;
    }

    public static void main(String[] args) {
        List<List<String>> comps = strongComponents(deps);
        Map<String, Integer> id = new HashMap<>();
        for (int i = 0; i < comps.size(); i++) for (String v : comps.get(i)) id.put(v, i);
        System.out.println("components, in the order found:");
        for (int i = 0; i < comps.size(); i++)
            System.out.println("  C" + i + " " + comps.get(i) + (comps.get(i).size() > 1 ? "  <- cycle" : ""));

        // The condensation: one vertex per component, an edge wherever some edge crosses components.
        SortedSet<String> dag = new TreeSet<>();
        for (var e : deps.entrySet())
            for (String w : e.getValue())
                if (!id.get(e.getKey()).equals(id.get(w))) dag.add("C" + id.get(e.getKey()) + " -> C" + id.get(w));
        System.out.println("condensation edges: " + dag);
    }
}
