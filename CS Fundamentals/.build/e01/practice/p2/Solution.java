import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class Practice {
    static final boolean RED = true, BLACK = false;

    static class Node {
        final String key;
        boolean color;
        Node left, right;
        Node(String key, boolean color) { this.key = key; this.color = color; }
    }

    static boolean isRed(Node n) { return n != null && n.color == RED; }

    static Node rotateLeft(Node h) {
        Node x = h.right;
        h.right = x.left; x.left = h;
        x.color = h.color; h.color = RED;
        return x;
    }
    static Node rotateRight(Node h) {
        Node x = h.left;
        h.left = x.right; x.right = h;
        x.color = h.color; h.color = RED;
        return x;
    }
    static void flipColors(Node h) {
        h.color = !h.color; h.left.color = !h.left.color; h.right.color = !h.right.color;
    }

    static class Llrb {
        Node root;

        void put(String key) {
            root = put(root, key);
            root.color = BLACK;
        }

        private Node put(Node h, String key) {
            if (h == null) return new Node(key, RED);
            int c = key.compareTo(h.key);
            if (c < 0) h.left = put(h.left, key); else if (c > 0) h.right = put(h.right, key);
            if (isRed(h.right) && !isRed(h.left)) h = rotateLeft(h);       // a red link must lean left
            if (isRed(h.left) && isRed(h.left.left)) h = rotateRight(h);   // two reds in a row: balance the 4-node
            if (isRed(h.left) && isRed(h.right)) flipColors(h);            // split the 4-node, pass the middle up
            return h;
        }
    }

    // CHECKS
    static Llrb build(List<String> keys) { Llrb t = new Llrb(); for (String k : keys) t.put(k); return t; }

    // Invariant checker. Returns the black height (the height of the 2-3 tree).
    static int verify(Node n) {
        if (n == null) return 0;
        if (isRed(n.right)) throw new IllegalStateException("red right link at " + n.key);
        if (isRed(n) && isRed(n.left)) throw new IllegalStateException("two reds in a row at " + n.key);
        int bl = verify(n.left), br = verify(n.right);
        if (bl != br) throw new IllegalStateException("black links differ at " + n.key);
        return bl + (isRed(n) ? 0 : 1);
    }

    static int height(Node n) { return n == null ? 0 : 1 + Math.max(height(n.left), height(n.right)); }

    // The 2-3 tree, level by level: a red left child joins its parent's node.
    static String twoThree(Node root) {
        List<String> levels = new ArrayList<>();
        List<Node> level = root == null ? List.of() : List.of(root);
        while (!level.isEmpty()) {
            List<Node> next = new ArrayList<>();
            List<String> nodes = new ArrayList<>();
            for (Node n : level) {
                Node l = n.left;
                List<Node> kids = new ArrayList<>();
                if (isRed(l)) { nodes.add("[" + l.key + " " + n.key + "]"); kids.add(l.left); kids.add(l.right); }
                else { nodes.add("[" + n.key + "]"); kids.add(n.left); }
                kids.add(n.right);
                for (Node k : kids) if (k != null) next.add(k);
            }
            levels.add(String.join(" ", nodes));
            level = next;
        }
        return String.join(" | ", levels);
    }

    public static void main(String[] args) {
        check("two keys make one 3-node", "[A B]", () -> twoThree(build(List.of("A", "B")).root));
        check("a third key splits the 3-node", "[B] | [A] [C]", () -> twoThree(build(List.of("A", "B", "C")).root));
        check("descending keys split too", "[B] | [A] [C]", () -> twoThree(build(List.of("C", "B", "A")).root));
        check("the algs4 trace builds the book's tree", "[M] | [E] [R] | [A C] [H L] [P] [S X]",
              () -> twoThree(build(List.of("S E A R C H X M P L".split(" "))).root));
        check("sorted inserts keep every invariant", true, () -> {
            List<String> keys = new ArrayList<>();
            for (int i = 1000; i <= 2999; i++) keys.add("k" + i);
            Llrb t = build(keys);
            return height(t.root) <= 2 * verify(t.root);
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
