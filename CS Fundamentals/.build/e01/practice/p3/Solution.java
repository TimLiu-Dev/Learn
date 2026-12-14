import java.util.Objects;
import java.util.Random;

public class Practice {
    static class Node {
        final int key, priority;
        Node left, right;
        Node(int key, int priority) { this.key = key; this.priority = priority; }
    }

    static Node rotateRight(Node y) { Node x = y.left; y.left = x.right; x.right = y; return x; }
    static Node rotateLeft(Node x) { Node y = x.right; x.right = y.left; y.left = x; return y; }

    static Node insert(Node n, int key, int priority) {
        if (n == null) return new Node(key, priority);
        if (key < n.key) {
            n.left = insert(n.left, key, priority);
            if (n.left.priority < n.priority) return rotateRight(n);   // child wins: lift it
        } else if (key > n.key) {
            n.right = insert(n.right, key, priority);
            if (n.right.priority < n.priority) return rotateLeft(n);
        }
        return n;
    }

    // CHECKS
    static String shape(Node n) {
        if (n == null) return ".";
        if (n.left == null && n.right == null) return "" + n.key;
        return "(" + shape(n.left) + " " + n.key + " " + shape(n.right) + ")";
    }
    static int height(Node n) { return n == null ? 0 : 1 + Math.max(height(n.left), height(n.right)); }

    // Invariant checker: BST order on keys, min-heap order on priorities.
    static void verify(Node n, long lo, long hi) {
        if (n == null) return;
        if (n.key <= lo || n.key >= hi) throw new IllegalStateException("order broken at " + n.key);
        if (n.left != null && n.left.priority < n.priority) throw new IllegalStateException("heap broken at " + n.left.key);
        if (n.right != null && n.right.priority < n.priority) throw new IllegalStateException("heap broken at " + n.right.key);
        verify(n.left, lo, n.key); verify(n.right, n.key, hi);
    }

    static Node build(int[][] pairs) { Node r = null; for (int[] p : pairs) r = insert(r, p[0], p[1]); return r; }

    public static void main(String[] args) {
        check("the smallest priority ends at the root", "((1 2 .) 3 .)", () -> shape(build(new int[][] {{1, 50}, {2, 30}, {3, 10}})));
        check("a left child is rotated up too", "(. 1 (. 2 3))", () -> shape(build(new int[][] {{3, 50}, {2, 30}, {1, 10}})));
        check("the shape is the BST built in priority order", "(((. 1 2) 3 .) 4 (5 6 7))",
              () -> shape(build(new int[][] {{1, 40}, {2, 70}, {3, 20}, {4, 10}, {5, 60}, {6, 30}, {7, 50}})));
        check("sorted keys with random priorities stay shallow", true, () -> {
            Random rnd = new Random(42);
            Node r = null;
            for (int k = 1; k <= 2000; k++) r = insert(r, k, rnd.nextInt());
            verify(r, Long.MIN_VALUE, Long.MAX_VALUE);
            return height(r) < 40;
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
