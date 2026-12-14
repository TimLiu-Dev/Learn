import java.util.Comparator;
import java.util.List;
import java.util.Random;
import java.util.stream.IntStream;

public class Treap {
    static class Node {
        final int key, priority;
        Node left, right;
        Node(int key, int priority) { this.key = key; this.priority = priority; }
    }

    static Node rotateRight(Node y) { Node x = y.left; y.left = x.right; x.right = y; return x; }
    static Node rotateLeft(Node x) { Node y = x.right; x.right = y.left; y.left = x; return y; }

    // BST insert by key, then rotate the new node up while its priority beats its parent's (a min-heap).
    static Node insert(Node n, int key, int priority) {
        if (n == null) return new Node(key, priority);
        if (key < n.key) {
            n.left = insert(n.left, key, priority);
            if (n.left.priority < n.priority) return rotateRight(n);
        } else if (key > n.key) {
            n.right = insert(n.right, key, priority);
            if (n.right.priority < n.priority) return rotateLeft(n);
        }
        return n;
    }

    // Invariant checker: BST order on keys, heap order on priorities.
    static void verify(Node n, Integer lo, Integer hi) {
        if (n == null) return;
        if ((lo != null && n.key <= lo) || (hi != null && n.key >= hi))
            throw new IllegalStateException("order broken at " + n.key);
        if (n.left != null && n.left.priority < n.priority) throw new IllegalStateException("heap broken at " + n.left.key);
        if (n.right != null && n.right.priority < n.priority) throw new IllegalStateException("heap broken at " + n.right.key);
        verify(n.left, lo, n.key); verify(n.right, n.key, hi);
    }

    static Node plainInsert(Node n, int key) {                 // L20's BST, no rotations
        if (n == null) return new Node(key, 0);
        if (key < n.key) n.left = plainInsert(n.left, key); else if (key > n.key) n.right = plainInsert(n.right, key);
        return n;
    }

    static String shape(Node n) {
        if (n == null) return ".";
        if (n.left == null && n.right == null) return "" + n.key;
        return "(" + shape(n.left) + " " + n.key + " " + shape(n.right) + ")";
    }
    static int height(Node n) { return n == null ? 0 : 1 + Math.max(height(n.left), height(n.right)); }
    static long depthSum(Node n, int d) { return n == null ? 0 : d + depthSum(n.left, d + 1) + depthSum(n.right, d + 1); }

    public static void main(String[] args) {
        // Sorted keys with hand-picked priorities: the treap is the plain BST built in priority order.
        List<Integer> keys = List.of(1, 2, 3, 4, 5, 6, 7);
        List<Integer> prios = List.of(40, 70, 20, 10, 60, 30, 50);
        Node t = null;
        for (int i = 0; i < keys.size(); i++) t = insert(t, keys.get(i), prios.get(i));
        Node p = null;
        for (int i : IntStream.range(0, keys.size()).boxed().sorted(Comparator.comparing(prios::get)).toList())
            p = plainInsert(p, keys.get(i));
        System.out.println("treap:                 " + shape(t));
        System.out.println("BST in priority order: " + shape(p));

        // Sorted input, random priorities: balanced in expectation, whatever the key order.
        Random rnd = new Random(42);
        for (int n : new int[] {1_000, 1_000_000}) {
            Node root = null;
            for (int k = 1; k <= n; k++) root = insert(root, k, rnd.nextInt());
            verify(root, null, null);
            System.out.printf("sorted n=%-8d height %2d   average depth %.1f   2 ln n = %.1f%n",
                n, height(root), (double) depthSum(root, 1) / n, 2 * Math.log(n));
        }
    }
}
