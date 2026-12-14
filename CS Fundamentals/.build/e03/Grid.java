import java.util.*;
import java.util.function.IntUnaryOperator;

// A* vs Dijkstra on a grid: 4-way moves, each step costs 1, '#' is a wall.
public class Grid {
    static final String[] map = {
        "....................",
        "....................",
        "..S.........#.......",
        "............#.......",
        "............#.......",
        "............#....G..",
        "............#.......",
        "........#####.......",
        "....................",
        "....................",
    };
    static final int rows = map.length, cols = map[0].length();

    static int find(char ch) {
        for (int r = 0; r < rows; r++) if (map[r].indexOf(ch) >= 0) return r * cols + map[r].indexOf(ch);
        throw new IllegalArgumentException("no " + ch);
    }

    record Result(int dist, Set<Integer> expanded, List<Integer> path) { }

    // One search, two behaviours: h = 0 is Dijkstra; Manhattan distance makes it A*.
    static Result search(int start, int goal, IntUnaryOperator h) {
        int[] g = new int[rows * cols];                     // best known cost from start
        Arrays.fill(g, Integer.MAX_VALUE);
        int[] parent = new int[rows * cols];
        Arrays.fill(parent, -1);
        Set<Integer> expanded = new LinkedHashSet<>();
        // Queue entries are {f = g + h, h, cell}; ties on f go to the cell nearer the goal.
        PriorityQueue<int[]> pq = new PriorityQueue<>(Comparator.<int[]>comparingInt(e -> e[0])
            .thenComparingInt(e -> e[1]).thenComparingInt(e -> e[2]));
        g[start] = 0;
        pq.add(new int[] {h.applyAsInt(start), h.applyAsInt(start), start});
        int[][] moves = {{-1, 0}, {1, 0}, {0, -1}, {0, 1}};
        while (!pq.isEmpty()) {
            int cell = pq.poll()[2];
            if (!expanded.add(cell)) continue;              // stale entry
            if (cell == goal) break;                        // polled, so final: stop early
            int r = cell / cols, c = cell % cols;
            for (int[] m : moves) {
                int nr = r + m[0], nc = c + m[1];
                if (nr < 0 || nr >= rows || nc < 0 || nc >= cols || map[nr].charAt(nc) == '#') continue;
                int next = nr * cols + nc;
                if (g[cell] + 1 < g[next]) {                // relax, exactly as in Dijkstra
                    g[next] = g[cell] + 1;
                    parent[next] = cell;
                    pq.add(new int[] {g[next] + h.applyAsInt(next), h.applyAsInt(next), next});
                }
            }
        }
        List<Integer> path = new ArrayList<>();
        for (int v = goal; v != -1; v = parent[v]) path.add(v);
        Collections.reverse(path);
        return new Result(g[goal], expanded, path);
    }

    static String[] draw(Result res) {
        String[] out = new String[rows];
        for (int r = 0; r < rows; r++) {
            StringBuilder sb = new StringBuilder();
            for (int c = 0; c < cols; c++) {
                int cell = r * cols + c;
                char ch = map[r].charAt(c);
                if (ch != '.') sb.append(ch);
                else if (res.path().contains(cell)) sb.append('*');
                else if (res.expanded().contains(cell)) sb.append('o');
                else sb.append('.');
            }
            out[r] = sb.toString();
        }
        return out;
    }

    public static void main(String[] args) {
        int s = find('S'), t = find('G');
        IntUnaryOperator manhattan = v -> Math.abs(v / cols - t / cols) + Math.abs(v % cols - t % cols);
        Result dijkstra = search(s, t, v -> 0);
        Result astar = search(s, t, manhattan);
        System.out.println("dijkstra: distance " + dijkstra.dist() + ", expanded " + dijkstra.expanded().size() + " cells");
        System.out.println("a-star:   distance " + astar.dist() + ", expanded " + astar.expanded().size() + " cells");
        System.out.println(String.format("%-" + (cols + 3) + "s", "dijkstra") + "a-star");
        String[] a = draw(dijkstra), b = draw(astar);
        for (int r = 0; r < rows; r++) System.out.println(a[r] + "   " + b[r]);
    }
}
