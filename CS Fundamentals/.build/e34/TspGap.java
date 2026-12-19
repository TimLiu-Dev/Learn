import java.util.Random;

public class TspGap {
    // Hamiltonian cycle -> TSP with a gap: edges of G cost 1, non-edges cost rho·n + 1.
    static int best;

    static int optimalTour(int[][] d) {
        best = Integer.MAX_VALUE;
        extend(d, 0, 1, 0, 1);
        return best;
    }

    static void extend(int[][] d, int last, int used, int cost, int count) {
        if (cost >= best) return;
        if (count == d.length) { best = Math.min(best, cost + d[last][0]); return; }
        for (int v = 1; v < d.length; v++) if ((used >> v & 1) == 0) extend(d, v, used | (1 << v), cost + d[last][v], count + 1);
    }

    static boolean hasHamiltonianCycle(boolean[][] adj, int last, int used, int count) {
        if (count == adj.length) return adj[last][0];
        for (int v = 1; v < adj.length; v++)
            if ((used >> v & 1) == 0 && adj[last][v] && hasHamiltonianCycle(adj, v, used | (1 << v), count + 1)) return true;
        return false;
    }

    public static void main(String[] args) {
        int n = 8, rho = 2;
        Random rnd = new Random(39);
        int ham = 0, hamAtN = 0, other = 0, otherAbove = 0, cheapestOther = Integer.MAX_VALUE;
        for (int t = 0; t < 200; t++) {
            boolean[][] adj = new boolean[n][n];
            for (int u = 0; u < n; u++) for (int v = u + 1; v < n; v++) if (rnd.nextInt(100) < 35) { adj[u][v] = true; adj[v][u] = true; }
            int[][] d = new int[n][n];
            for (int u = 0; u < n; u++) for (int v = 0; v < n; v++) d[u][v] = adj[u][v] ? 1 : rho * n + 1;
            int opt = optimalTour(d);
            if (hasHamiltonianCycle(adj, 0, 1, 1)) { ham++; if (opt == n) hamAtN++; }
            else { other++; if (opt > rho * n) otherAbove++; cheapestOther = Math.min(cheapestOther, opt); }
        }
        System.out.println("200 random graphs on " + n + " vertices; non-edges cost rho·n + 1 = " + (rho * n + 1));
        System.out.println("  Hamiltonian: " + ham + ", and the optimal tour costs exactly n = " + n + " in " + hamAtN + " of them");
        System.out.println("  not Hamiltonian: " + other + ", and the optimal tour costs more than rho·n = " + rho * n + " in " + otherAbove + " (cheapest " + cheapestOther + ")");
        System.out.println("so a rho = " + rho + " approximation returns <= " + rho * n + " exactly for the Hamiltonian graphs");
    }
}
