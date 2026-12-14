import java.util.List;
import java.util.Objects;
import java.util.Random;

public class Practice {
    static class Node {
        final int key;
        Node left, right;
        int height = 1;
        Node(int key) { this.key = key; }
    }

    static int h(Node n) { return n == null ? 0 : n.height; }
    static void update(Node n) { n.height = 1 + Math.max(h(n.left), h(n.right)); }
    static int balance(Node n) { return h(n.left) - h(n.right); }

    static Node rotateRight(Node y) { Node x = y.left; y.left = x.right; x.right = y; update(y); update(x); return x; }
    static Node rotateLeft(Node x) { Node y = x.right; x.right = y.left; y.left = x; update(x); update(y); return y; }

    static Node rebalance(Node n) {
        update(n);
        int b = balance(n);
        if (b > 1) {                                                // left side too tall
            if (balance(n.left) < 0) n.left = rotateLeft(n.left);     // LR: turn it into LL first
            return rotateRight(n);
        }
        if (b < -1) {                                               // right side too tall
            if (balance(n.right) > 0) n.right = rotateRight(n.right); // RL: turn it into RR first
            return rotateLeft(n);
        }
        return n;
    }

    static Node insert(Node n, int key) {
        if (n == null) return new Node(key);
        if (key < n.key) n.left = insert(n.left, key);
        else if (key > n.key) n.right = insert(n.right, key);
        else return n;
        return rebalance(n);
    }

    // CHECKS
    static Node build(Iterable<Integer> keys) { Node r = null; for (int k : keys) r = insert(r, k); return r; }

    static String shape(Node n) {
        if (n == null) return ".";
        if (n.left == null && n.right == null) return "" + n.key;
        return "(" + shape(n.left) + " " + n.key + " " + shape(n.right) + ")";
    }

    // Invariant checker: order, stored heights, balance. Returns the height.
    static int verify(Node n, long lo, long hi) {
        if (n == null) return 0;
        if (n.key <= lo || n.key >= hi) throw new IllegalStateException("order broken at " + n.key);
        int hl = verify(n.left, lo, n.key), hr = verify(n.right, n.key, hi);
        if (n.height != 1 + Math.max(hl, hr)) throw new IllegalStateException("stale height at " + n.key);
        if (Math.abs(hl - hr) > 1) throw new IllegalStateException("unbalanced at " + n.key + " in " + shape(n));
        return n.height;
    }

    static List<Integer> range(int from, int to) { return java.util.stream.IntStream.rangeClosed(from, to).boxed().toList(); }

    public static void main(String[] args) {
        check("LL: insert 3 2 1", "(1 2 3)", () -> shape(build(List.of(3, 2, 1))));
        check("RR: insert 1 2 3", "(1 2 3)", () -> shape(build(List.of(1, 2, 3))));
        check("LR: insert 3 1 2", "(1 2 3)", () -> shape(build(List.of(3, 1, 2))));
        check("RL: insert 1 3 2", "(1 2 3)", () -> shape(build(List.of(1, 3, 2))));
        check("a double rotation deeper in the tree", "((10 20 25) 30 (. 50 70))", () -> shape(build(List.of(50, 20, 70, 10, 30, 25))));
        check("1023 sorted keys give height 10", 10, () -> verify(build(range(1, 1023)), Long.MIN_VALUE, Long.MAX_VALUE));
        check("random inserts keep every invariant", true, () -> {
            Random rnd = new Random(7);
            Node r = null;
            for (int i = 0; i < 2000; i++) r = insert(r, rnd.nextInt(10_000));
            verify(r, Long.MIN_VALUE, Long.MAX_VALUE);
            return true;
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
