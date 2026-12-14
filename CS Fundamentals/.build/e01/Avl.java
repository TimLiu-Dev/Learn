import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

public class Avl {
    static class Node {
        final int key;
        Node left, right;
        int height = 1;                                  // nodes on the longest path down (L20's convention)
        Node(int key) { this.key = key; }
    }

    static int h(Node n) { return n == null ? 0 : n.height; }
    static int balance(Node n) { return h(n.left) - h(n.right); }   // +2 = too left-heavy, -2 = too right-heavy
    static void update(Node n) { n.height = 1 + Math.max(h(n.left), h(n.right)); }

    // L20's rotation, plus height repair: the lower node first, then the new top.
    static Node rotateRight(Node y) {
        Node x = y.left;
        y.left = x.right;
        x.right = y;
        update(y); update(x);
        return x;
    }
    static Node rotateLeft(Node x) {
        Node y = x.right;
        x.right = y.left;
        y.left = x;
        update(x); update(y);
        return y;
    }

    static String lastCase = "";
    static int rotations = 0;

    // The four cases, named by the path from n down to the too-tall grandchild.
    static Node rebalance(Node n) {
        update(n);
        int b = balance(n);
        if (b > 1 && balance(n.left) >= 0) { lastCase = "LL: right at " + n.key; rotations++; return rotateRight(n); }
        if (b > 1) { lastCase = "LR: left at " + n.left.key + ", right at " + n.key; rotations += 2;
                     n.left = rotateLeft(n.left); return rotateRight(n); }
        if (b < -1 && balance(n.right) <= 0) { lastCase = "RR: left at " + n.key; rotations++; return rotateLeft(n); }
        if (b < -1) { lastCase = "RL: right at " + n.right.key + ", left at " + n.key; rotations += 2;
                      n.right = rotateRight(n.right); return rotateLeft(n); }
        return n;
    }

    // L20's recursive insert; the only new line is the rebalance on the way back up.
    static Node insert(Node n, int key) {
        if (n == null) return new Node(key);
        if (key < n.key) n.left = insert(n.left, key);
        else if (key > n.key) n.right = insert(n.right, key);
        else return n;                                   // duplicate: nothing changed below
        return rebalance(n);
    }

    // Invariant checker: BST order, stored heights correct, every balance in -1..1. Returns the height.
    static int verify(Node n, Integer lo, Integer hi) {
        if (n == null) return 0;
        if ((lo != null && n.key <= lo) || (hi != null && n.key >= hi))
            throw new IllegalStateException("order broken at " + n.key);
        int hl = verify(n.left, lo, n.key), hr = verify(n.right, n.key, hi);
        if (n.height != 1 + Math.max(hl, hr)) throw new IllegalStateException("stale height at " + n.key);
        if (Math.abs(hl - hr) > 1)
            throw new IllegalStateException("unbalanced at " + n.key + ": left " + hl + ", right " + hr);
        return n.height;
    }

    static String shape(Node n) {
        if (n == null) return ".";
        if (n.left == null && n.right == null) return "" + n.key;
        return "(" + shape(n.left) + " " + n.key + " " + shape(n.right) + ")";
    }

    // L20's plain BST, built with a loop so a deep stick can't overflow the stack. Returns its height.
    static int plainHeight(int n) {
        Node root = new Node(1);
        int tallest = 1;
        for (int k = 2; k <= n; k++) {
            Node cur = root; int depth = 1;
            while (true) {
                depth++;
                Node next = k < cur.key ? cur.left : cur.right;
                if (next == null) { if (k < cur.key) cur.left = new Node(k); else cur.right = new Node(k); break; }
                cur = next;
            }
            tallest = Math.max(tallest, depth);
        }
        return tallest;
    }

    public static void main(String[] args) {
        for (List<Integer> keys : List.of(List.of(3, 2, 1), List.of(1, 2, 3), List.of(3, 1, 2), List.of(1, 3, 2))) {
            Node root = null;
            for (int k : keys) root = insert(root, k);
            System.out.printf("insert %s  %-25s -> %s%n", keys, lastCase, shape(root));
        }
        System.out.println("sorted n   plain BST   AVL height   log2(n)   rotations");
        for (int n : new int[] {1_000, 10_000, 100_000, 1_000_000}) {
            Node root = null;
            rotations = 0;
            for (int k = 1; k <= n; k++) root = insert(root, k);
            int height = verify(root, null, null);       // throws if any invariant is broken
            String plain = n <= 10_000 ? String.format("%9d", plainHeight(n)) : "too slow";   // O(n^2) to build
            System.out.printf("%8d   %9s   %10d   %7.2f   %9d%n", n, plain, height, Math.log(n) / Math.log(2), rotations);
        }
        List<Integer> shuffled = new ArrayList<>();
        for (int k = 1; k <= 1_000_000; k++) shuffled.add(k);
        Collections.shuffle(shuffled, new Random(42));
        Node root = null;
        for (int k : shuffled) root = insert(root, k);
        System.out.println("shuffled 1,000,000: AVL height " + verify(root, null, null));
    }
}
