import java.util.ArrayList;
import java.util.Collections;
import java.util.Random;
import java.util.List;

public class Llrb<K extends Comparable<K>> {
    static final boolean RED = true, BLACK = false;

    // color = the color of the link from the parent to this node (Sedgewick & Wayne's convention).
    static class Node<K> {
        final K key;
        boolean color;
        Node<K> left, right;
        Node(K key, boolean color) { this.key = key; this.color = color; }
    }

    static boolean isRed(Node<?> n) { return n != null && n.color == RED; }
    static int flips = 0, rotations = 0;

    static <K> Node<K> rotateLeft(Node<K> h) {                // a right-leaning red link now leans left
        Node<K> x = h.right;
        h.right = x.left; x.left = h;
        x.color = h.color; h.color = RED;
        rotations++;
        return x;
    }
    static <K> Node<K> rotateRight(Node<K> h) {               // a left-leaning red link now leans right
        Node<K> x = h.left;
        h.left = x.right; x.right = h;
        x.color = h.color; h.color = RED;
        rotations++;
        return x;
    }
    static void flipColors(Node<?> h) {                       // split a temporary 4-node
        h.color = !h.color; h.left.color = !h.left.color; h.right.color = !h.right.color;
        flips++;
    }

    Node<K> root;

    void put(K key) {
        root = put(root, key);
        root.color = BLACK;
    }

    private Node<K> put(Node<K> h, K key) {
        if (h == null) return new Node<>(key, RED);           // a new key always joins an existing node
        int c = key.compareTo(h.key);
        if (c < 0) h.left = put(h.left, key); else if (c > 0) h.right = put(h.right, key);
        if (isRed(h.right) && !isRed(h.left)) h = rotateLeft(h);       // lean left
        if (isRed(h.left) && isRed(h.left.left)) h = rotateRight(h);   // balance a 4-node
        if (isRed(h.left) && isRed(h.right)) flipColors(h);            // split it
        return h;
    }

    // Invariant checker: BST order, no red right links, no two reds in a row, perfect black balance.
    int verify() {
        if (isRed(root)) throw new IllegalStateException("red root");
        return verify(root, null, null);
    }
    private int verify(Node<K> n, K lo, K hi) {               // returns black height
        if (n == null) return 0;
        if ((lo != null && n.key.compareTo(lo) <= 0) || (hi != null && n.key.compareTo(hi) >= 0))
            throw new IllegalStateException("order broken at " + n.key);
        if (isRed(n.right)) throw new IllegalStateException("red right link at " + n.key);
        if (isRed(n) && isRed(n.left)) throw new IllegalStateException("two reds in a row at " + n.key);
        int bl = verify(n.left, lo, n.key), br = verify(n.right, n.key, hi);
        if (bl != br) throw new IllegalStateException("black heights differ at " + n.key + ": " + bl + " vs " + br);
        return bl + (isRed(n) ? 0 : 1);
    }

    int height() { return height(root); }
    int height(Node<K> n) { return n == null ? 0 : 1 + Math.max(height(n.left), height(n.right)); }

    // The 2-3 tree this LLRB stands for, one level per line: a red left child joins its parent's node.
    String twoThree() {
        List<String> levels = new ArrayList<>();
        List<Node<K>> level = root == null ? List.of() : List.of(root);
        while (!level.isEmpty()) {
            List<Node<K>> next = new ArrayList<>();
            List<String> nodes = new ArrayList<>();
            for (Node<K> n : level) {
                Node<K> l = n.left;
                List<Node<K>> kids = new ArrayList<>();
                if (isRed(l)) { nodes.add("[" + l.key + " " + n.key + "]"); kids.add(l.left); kids.add(l.right); }
                else { nodes.add("[" + n.key + "]"); kids.add(n.left); }
                kids.add(n.right);
                for (Node<K> k : kids) if (k != null) next.add(k);
            }
            levels.add(String.join(" ", nodes));
            level = next;
        }
        return String.join(" | ", levels);
    }

    public static void main(String[] args) {
        Llrb<String> t = new Llrb<>();
        for (String k : "S E A R C H X M P L".split(" ")) {
            flips = 0; rotations = 0;
            t.put(k);
            t.verify();
            System.out.println("put " + k + "  rot=" + rotations + " flip=" + flips + "   " + t.twoThree());
        }
        System.out.println("sorted n   LLRB height   2-3 height   2 lg n   flips");
        for (int n : new int[] {1_000, 10_000, 100_000, 1_000_000}) {
            Llrb<Integer> s = new Llrb<>();
            flips = 0;
            for (int k = 1; k <= n; k++) s.put(k);
            int blackHeight = s.verify();                     // every root-to-null path has this many black nodes
            System.out.printf("%8d   %11d   %10d   %6.1f   %5d%n", n, s.height(), blackHeight, 2 * Math.log(n) / Math.log(2), flips);
        }
        List<Integer> shuffled = new ArrayList<>();
        for (int k = 1; k <= 1_000_000; k++) shuffled.add(k);
        Collections.shuffle(shuffled, new Random(42));
        Llrb<Integer> r = new Llrb<>();
        for (int k : shuffled) r.put(k);
        System.out.println("shuffled 1,000,000: LLRB height " + r.height() + ", 2-3 height " + r.verify());
    }
}
