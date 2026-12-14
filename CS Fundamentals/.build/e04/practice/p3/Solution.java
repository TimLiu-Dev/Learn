import java.util.*;

public class Practice {
    record Pt(double x, double y) {
        double get(int axis) { return axis == 0 ? x : y; }
        double dist2(Pt o) { return (x - o.x) * (x - o.x) + (y - o.y) * (y - o.y); }
    }

    record Node(Pt p, int axis, Node left, Node right) {}

    // Given: split at the median, alternating x and y.
    static Node build(List<Pt> pts, int depth) {
        if (pts.isEmpty()) return null;
        int axis = depth % 2;
        pts.sort(Comparator.comparingDouble(p -> p.get(axis)));
        int mid = pts.size() / 2;
        return new Node(pts.get(mid), axis, build(pts.subList(0, mid), depth + 1), build(pts.subList(mid + 1, pts.size()), depth + 1));
    }

    static int visited = 0;                                  // the checks read this

    static Pt nearest(Node node, Pt q, Pt best) {
        if (node == null) return best;
        visited++;
        Pt b = best == null || q.dist2(node.p()) < q.dist2(best) ? node.p() : best;
        double diff = q.get(node.axis()) - node.p().get(node.axis());   // signed distance to the splitting line
        Node near = diff < 0 ? node.left() : node.right(), far = diff < 0 ? node.right() : node.left();
        b = nearest(near, q, b);
        if (diff * diff < q.dist2(b)) b = nearest(far, q, b);   // the line is closer than the best: look across
        return b;
    }

    // CHECKS
    public static void main(String[] args) {
        List<Pt> pts = List.of(new Pt(2, 3), new Pt(5, 4), new Pt(9, 6), new Pt(4, 7), new Pt(8, 1), new Pt(7, 2));
        check("the classic six points", new Pt(8, 1), () -> nearest(build(new ArrayList<>(pts), 0), new Pt(9, 2), null));
        check("a query on a point finds it", new Pt(4, 7), () -> nearest(build(new ArrayList<>(pts), 0), new Pt(4, 7), null));
        check("an empty tree gives null", null, () -> nearest(build(new ArrayList<>(), 0), new Pt(1, 1), null));
        check("the answer may be across the split", new Pt(5, 0), () -> nearest(build(new ArrayList<>(List.of(
                new Pt(5, 0), new Pt(4, 10), new Pt(6, 0.5), new Pt(0, 0))), 0), new Pt(4.9, 0.2), null));
        check("agrees with brute force on random points", true, () -> {
            Random rnd = new Random(2);
            for (int t = 0; t < 50; t++) {
                List<Pt> ps = new ArrayList<>();
                for (int i = 1 + rnd.nextInt(199); i > 0; i--) ps.add(new Pt(rnd.nextDouble() * 10, rnd.nextDouble() * 10));
                Node root = build(new ArrayList<>(ps), 0);
                for (int k = 0; k < 20; k++) {
                    Pt q = new Pt(rnd.nextDouble() * 12 - 1, rnd.nextDouble() * 12 - 1);
                    double expected = Double.MAX_VALUE;
                    for (Pt p : ps) expected = Math.min(expected, q.dist2(p));
                    if (q.dist2(nearest(root, q, null)) != expected) return "query " + q;
                }
            }
            return true;
        });
        check("pruning skips most of a big tree", true, () -> {
            Random rnd = new Random(3);
            List<Pt> ps = new ArrayList<>();
            for (int i = 0; i < 20_000; i++) ps.add(new Pt(rnd.nextDouble() * 100, rnd.nextDouble() * 100));
            Node root = build(ps, 0);
            visited = 0;
            for (int k = 0; k < 100; k++) nearest(root, new Pt(rnd.nextDouble() * 100, rnd.nextDouble() * 100), null);
            return visited / 100 < 200 ? true : "visited " + visited / 100 + " nodes per query";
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
