import java.util.*;

public class Practice {
    record Found(int dist, int expanded) { }

    // '#' is a wall. Returns null when the goal is unreachable.
    static Found aStar(String[] grid, int sr, int sc, int gr, int gc) {
        int rows = grid.length, cols = grid[0].length();
        int[][] g = new int[rows][cols];
        for (int[] row : g) Arrays.fill(row, Integer.MAX_VALUE);   // best known cost from start
        boolean[][] done = new boolean[rows][cols];
        int expanded = 0;
        PriorityQueue<int[]> pq = new PriorityQueue<>(
            Comparator.<int[]>comparingInt(e -> e[0]).thenComparingInt(e -> e[1]));   // {f, h, row, col}
        int h0 = Math.abs(sr - gr) + Math.abs(sc - gc);
        g[sr][sc] = 0;
        pq.add(new int[] {h0, h0, sr, sc});
        while (!pq.isEmpty()) {
            int[] e = pq.poll();
            int r = e[2], c = e[3];
            if (done[r][c]) continue;                                // stale
            done[r][c] = true;
            expanded++;
            if (r == gr && c == gc) return new Found(g[r][c], expanded);
            for (int[] m : new int[][] {{-1, 0}, {1, 0}, {0, -1}, {0, 1}}) {
                int nr = r + m[0], nc = c + m[1];
                if (nr < 0 || nr >= rows || nc < 0 || nc >= cols || grid[nr].charAt(nc) == '#') continue;
                if (g[r][c] + 1 < g[nr][nc]) {
                    g[nr][nc] = g[r][c] + 1;
                    int h = Math.abs(nr - gr) + Math.abs(nc - gc);
                    pq.add(new int[] {g[nr][nc] + h, h, nr, nc});
                }
            }
        }
        return null;
    }

    // CHECKS
    static Map<Integer, Integer> bfs(String[] grid, int sr, int sc) {   // the oracle: key = row * 100 + col
        Map<Integer, Integer> dist = new HashMap<>(Map.of(sr * 100 + sc, 0));
        ArrayDeque<Integer> queue = new ArrayDeque<>(List.of(sr * 100 + sc));
        while (!queue.isEmpty()) {
            int cell = queue.removeFirst(), r = cell / 100, c = cell % 100;
            for (int[] m : new int[][] {{-1, 0}, {1, 0}, {0, -1}, {0, 1}}) {
                int nr = r + m[0], nc = c + m[1];
                if (nr >= 0 && nr < grid.length && nc >= 0 && nc < grid[nr].length() && grid[nr].charAt(nc) != '#'
                        && !dist.containsKey(nr * 100 + nc)) {
                    dist.put(nr * 100 + nc, dist.get(cell) + 1);
                    queue.addLast(nr * 100 + nc);
                }
            }
        }
        return dist;
    }

    public static void main(String[] args) {
        check("start equals goal", new Found(0, 1), () -> aStar(new String[] {"..."}, 0, 1, 0, 1));
        check("a wall forces a detour", 8, () -> aStar(new String[] {"..#..", "..#..", "....."}, 0, 0, 0, 4).dist());
        check("an unreachable goal gives null", null, () -> aStar(new String[] {"..#..", "..#..", "..#.."}, 0, 0, 2, 4));
        check("an open grid expands only the path", new Found(38, 39), () -> {
            String[] grid = new String[20];
            Arrays.fill(grid, ".".repeat(20));
            return aStar(grid, 0, 0, 19, 19);
        });
        check("matches BFS on 200 random grids and never expands past the goal", "all agree", () -> {
            Random rnd = new Random(3);
            for (int t = 0; t < 200; t++) {
                String[] grid = new String[8];
                for (int r = 0; r < 8; r++) {
                    char[] row = new char[10];
                    for (int c = 0; c < 10; c++) row[c] = rnd.nextInt(10) < 3 ? '#' : '.';
                    grid[r] = new String(row);
                }
                int sr = rnd.nextInt(8), sc = rnd.nextInt(10), gr = rnd.nextInt(8), gc = rnd.nextInt(10);
                if (grid[sr].charAt(sc) == '#' || grid[gr].charAt(gc) == '#') continue;
                Map<Integer, Integer> oracle = bfs(grid, sr, sc);
                Found got = aStar(grid, sr, sc, gr, gc);
                Integer want = oracle.get(gr * 100 + gc);
                if (!Objects.equals(want, got == null ? null : got.dist())) return "grid " + t + ": expected " + want + " but was " + got;
                if (got != null) {
                    long within = oracle.values().stream().filter(d -> d <= got.dist()).count();
                    if (got.expanded() > within) return "grid " + t + ": expanded " + got.expanded() + " but only " + within + " cells are that close";
                }
            }
            return "all agree";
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
