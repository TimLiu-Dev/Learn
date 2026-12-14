// Every place within r of q: the same pruning, with a fixed radius instead of a shrinking best.
import java.util.*;

public class Radius {
    record Pt(double x, double y) {
        double get(int axis) { return axis == 0 ? x : y; }
        double dist2(Pt o) { return (x - o.x) * (x - o.x) + (y - o.y) * (y - o.y); }
    }

    record Node(Pt p, int axis, Node left, Node right) {}

    static Node build(List<Pt> pts, int depth) {
        if (pts.isEmpty()) return null;
        int axis = depth % 2;
        pts.sort(Comparator.comparingDouble(p -> p.get(axis)));
        int mid = pts.size() / 2;
        return new Node(pts.get(mid), axis, build(pts.subList(0, mid), depth + 1), build(pts.subList(mid + 1, pts.size()), depth + 1));
    }

    static void within(Node node, Pt q, double r, List<Pt> out) {
        if (node == null) return;
        if (q.dist2(node.p()) <= r * r) out.add(node.p());
        double diff = q.get(node.axis()) - node.p().get(node.axis());
        if (diff <= r) within(node.left(), q, r, out);      // the circle reaches left of (or onto) the split line
        if (diff >= -r) within(node.right(), q, r, out);    // … and right of it
    }

    public static void main(String[] args) {
        Random rnd = new Random(5);
        List<Pt> places = new ArrayList<>();
        for (int i = 0; i < 100_000; i++) places.add(new Pt(rnd.nextDouble(100.0), rnd.nextDouble(100.0)));
        Node root = build(new ArrayList<>(places), 0);
        int total = 0;
        for (int t = 0; t < 1000; t++) {
            Pt q = new Pt(rnd.nextDouble(100.0), rnd.nextDouble(100.0));
            double r = rnd.nextDouble(0.0, 3.0);
            List<Pt> got = new ArrayList<>();
            within(root, q, r, got);
            Set<Pt> expected = new HashSet<>();
            for (Pt p : places) if (q.dist2(p) <= r * r) expected.add(p);
            if (!new HashSet<>(got).equals(expected)) throw new AssertionError("q=" + q + " r=" + r);
            total += got.size();
        }
        System.out.println("1,000 random radius queries agree with a full scan (" + total + " places found)");
        Pt me = new Pt(50.0, 50.0);
        List<Pt> near = new ArrayList<>();
        within(root, me, 0.5, near);
        near.sort(Comparator.comparingDouble(me::dist2));
        System.out.printf("%d places within 0.5 km of (50, 50); closest %.3f km%n", near.size(), Math.sqrt(me.dist2(near.get(0))));
    }
}
