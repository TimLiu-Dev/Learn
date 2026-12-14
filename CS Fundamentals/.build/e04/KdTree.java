// A 2-d tree: split the points at the median x, then the median y, alternating.
// Nearest-neighbour search skips any subtree whose side of the split is farther than the best so far.
import java.util.*;

public class KdTree {
    record Pt(double x, double y) {
        double get(int axis) { return axis == 0 ? x : y; }
        double dist2(Pt o) { return (x - o.x) * (x - o.x) + (y - o.y) * (y - o.y); }   // squared: no sqrt needed
    }

    record Node(Pt p, int axis, Node left, Node right) {}

    static Node build(List<Pt> pts, int depth) {
        if (pts.isEmpty()) return null;
        int axis = depth % 2;
        pts.sort(Comparator.comparingDouble(p -> p.get(axis)));   // simple: O(n log n) per level, O(n log² n) total
        int mid = pts.size() / 2;                            // the median splits the points in half
        return new Node(pts.get(mid), axis,
                build(pts.subList(0, mid), depth + 1), build(pts.subList(mid + 1, pts.size()), depth + 1));
    }

    static int visited = 0;

    static Pt nearest(Node node, Pt q, Pt best) {
        if (node == null) return best;
        visited++;
        Pt b = best == null || q.dist2(node.p()) < q.dist2(best) ? node.p() : best;
        double diff = q.get(node.axis()) - node.p().get(node.axis());   // which side of the split, how far
        Node near = diff < 0 ? node.left() : node.right(), far = diff < 0 ? node.right() : node.left();
        b = nearest(near, q, b);
        if (diff * diff < q.dist2(b)) b = nearest(far, q, b);   // prune: the far side can't be closer
        return b;
    }

    public static void main(String[] args) {
        Random rnd = new Random(2);
        List<Pt> places = new ArrayList<>();
        for (int i = 0; i < 100_000; i++) places.add(new Pt(rnd.nextDouble(100.0), rnd.nextDouble(100.0)));   // km
        long t0 = System.nanoTime();
        Node root = build(new ArrayList<>(places), 0);
        System.out.printf("built a 2-d tree of %d places in %.0f ms%n", places.size(), (System.nanoTime() - t0) / 1e6);

        List<Pt> queries = new ArrayList<>();
        for (int i = 0; i < 1000; i++) queries.add(new Pt(rnd.nextDouble(100.0), rnd.nextDouble(100.0)));
        t0 = System.nanoTime();
        List<Pt> brute = new ArrayList<>();
        for (Pt q : queries) brute.add(Collections.min(places, Comparator.comparingDouble(q::dist2)));
        double tb = (System.nanoTime() - t0) / 1e6;
        visited = 0;
        t0 = System.nanoTime();
        List<Pt> fast = new ArrayList<>();
        for (Pt q : queries) fast.add(nearest(root, q, null));
        double tk = (System.nanoTime() - t0) / 1e6;
        boolean same = true;
        for (int i = 0; i < queries.size(); i++) same &= queries.get(i).dist2(brute.get(i)) == queries.get(i).dist2(fast.get(i));
        System.out.printf("1,000 nearest-place queries: brute %.0f ms, 2-d tree %.1f ms; same distances: %b%n", tb, tk, same);
        System.out.println("average nodes visited per query: " + visited / queries.size() + " of " + places.size());

        Pt q = new Pt(50.0, 50.0), p = nearest(root, q, null);
        System.out.printf("nearest to (50, 50): (%.3f, %.3f), %.3f km away%n", p.x(), p.y(), Math.sqrt(q.dist2(p)));
    }
}
