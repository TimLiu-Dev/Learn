import java.util.*;

// Bipartite matching as max-flow: source -> each person -> each job they can do -> sink, capacity 1.
public class Matching {
    public static void main(String[] args) {
        Map<String, List<String>> canDo = new LinkedHashMap<>();
        canDo.put("Ana", List.of("backend", "mobile"));
        canDo.put("Ben", List.of("backend"));
        canDo.put("Chen", List.of("mobile", "data"));
        canDo.put("Dee", List.of("data", "ops"));
        List<String> jobs = canDo.values().stream().flatMap(List::stream).distinct().toList();
        List<String> names = new ArrayList<>(List.of("s"));    // vertex i is names.get(i)
        names.addAll(canDo.keySet());
        names.addAll(jobs);
        names.add("t");

        int n = names.size(), s = 0, t = n - 1;
        int[][] cap = new int[n][n];
        List<Set<Integer>> adj = new ArrayList<>();
        for (int i = 0; i < n; i++) adj.add(new LinkedHashSet<>());
        List<int[]> arcs = new ArrayList<>();
        for (var e : canDo.entrySet()) {
            int p = names.indexOf(e.getKey());
            arcs.add(new int[] {s, p});
            for (String j : e.getValue()) arcs.add(new int[] {p, names.indexOf(j)});
        }
        for (String j : jobs) arcs.add(new int[] {names.indexOf(j), t});
        for (int[] a : arcs) { cap[a[0]][a[1]] = 1; adj.get(a[0]).add(a[1]); adj.get(a[1]).add(a[0]); }

        int matched = 0;
        while (true) {                                          // Edmonds–Karp, as in MaxFlow.java
            int[] parent = new int[n];
            Arrays.fill(parent, -1);
            parent[s] = s;
            ArrayDeque<Integer> queue = new ArrayDeque<>(List.of(s));
            while (!queue.isEmpty() && parent[t] == -1) {
                int u = queue.removeFirst();
                for (int v : adj.get(u)) if (parent[v] == -1 && cap[u][v] > 0) { parent[v] = u; queue.addLast(v); }
            }
            if (parent[t] == -1) break;
            List<Integer> path = new ArrayList<>();
            for (int v = t; v != s; v = parent[v]) path.add(v);
            path.add(s);
            Collections.reverse(path);
            for (int i = 0; i + 1 < path.size(); i++) { cap[path.get(i)][path.get(i + 1)]--; cap[path.get(i + 1)][path.get(i)]++; }
            matched++;
            StringJoiner j = new StringJoiner(" -> ");
            for (int v : path) j.add(names.get(v));
            System.out.println("augment " + j);
        }
        System.out.println(matched + " of " + canDo.size() + " people matched:");
        for (String person : canDo.keySet()) {
            int p = names.indexOf(person);
            String job = "nothing";
            for (String jb : jobs) if (cap[names.indexOf(jb)][p] == 1) { job = jb; break; }   // flow on p -> job leaves 1 on job -> p
            System.out.println("  " + person + " -> " + job);
        }
    }
}
