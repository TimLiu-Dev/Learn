import java.util.Random;

public class UnionFind {
    // Union-find with a choice of union rule and optional path compression.
    // It counts every parent pointer followed by find(), so we can measure the work.
    static class UF {
        final int[] parent, size;
        final boolean bySize, compress;
        long steps = 0;

        UF(int n, boolean bySize, boolean compress) {
            parent = new int[n]; size = new int[n];
            for (int i = 0; i < n; i++) { parent[i] = i; size[i] = 1; }
            this.bySize = bySize; this.compress = compress;
        }

        int find(int x) {
            int r = x;
            while (parent[r] != r) { r = parent[r]; steps++; }
            if (compress) {                              // second pass: point the whole path at the root
                int y = x;
                while (parent[y] != r) { int next = parent[y]; parent[y] = r; y = next; }
            }
            return r;
        }

        void union(int a, int b) {
            int ra = find(a), rb = find(b);
            if (ra == rb) return;
            if (bySize && size[ra] > size[rb]) { int t = ra; ra = rb; rb = t; }   // ra is the smaller tree
            parent[ra] = rb;
            size[rb] += size[ra];
        }

        int height() {
            int best = 0;
            for (int v = 0; v < parent.length; v++) {
                int d = 0, x = v;
                while (parent[x] != x) { x = parent[x]; d++; }
                best = Math.max(best, d);
            }
            return best;
        }
    }

    public static void main(String[] args) {
        int n = 1 << 16;
        UF naive = new UF(n, false, false);
        for (int i = 0; i < n - 1; i++) naive.union(i, i + 1);
        System.out.println("n = " + n + ", lg n = 16");
        System.out.println("naive union, chained:              height " + naive.height());

        UF pairs = new UF(n, true, false);               // equal sizes every round: the worst case
        for (int s = 1; s < n; s *= 2)
            for (int i = 0; i < n; i += 2 * s) pairs.union(i, i + s);
        System.out.println("union by size, pairing rounds:     height " + pairs.height());

        Random rnd = new Random(33);
        int worst = 0;
        for (int run = 0; run < 200; run++) {
            UF uf = new UF(n, true, false);
            for (int k = 0; k < n; k++) uf.union(rnd.nextInt(n), rnd.nextInt(n));
            worst = Math.max(worst, uf.height());
        }
        System.out.println("union by size, 200 random runs:    worst height " + worst);

        for (boolean compress : new boolean[] {false, true}) {
            UF uf = new UF(n, true, compress);
            Random r = new Random(33);
            int finds = 0;
            for (int k = 0; k < 1_000_000; k++) {
                if (r.nextInt(4) == 0) uf.union(r.nextInt(n), r.nextInt(n)); else { uf.find(r.nextInt(n)); finds++; }
            }
            System.out.println(String.format("by size%s: %.3f pointer steps per find() call",
                compress ? " + path compression" : ", no compression  ", uf.steps / (finds + 2.0 * (1_000_000 - finds))));
        }
    }
}
