public class LlrbColors {
    static final boolean RED = true, BLACK = false;
    static class Node {
        int key; boolean color; Node left, right;
        Node(int key) { this.key = key; this.color = RED; }
    }
    static boolean isRed(Node n) { return n != null && n.color == RED; }

    static Node rotateLeft(Node h) {
        Node x = h.right; h.right = x.left; x.left = h;
        x.color = h.color; h.color = RED; return x;
    }
    static Node rotateRight(Node h) {
        Node x = h.left; h.left = x.right; x.right = h;
        x.color = h.color; h.color = RED; return x;
    }
    static void flip(Node h) { h.color = !h.color; h.left.color = !h.left.color; h.right.color = !h.right.color; }

    static Node put(Node h, int key) {
        if (h == null) return new Node(key);
        if (key < h.key) h.left = put(h.left, key); else if (key > h.key) h.right = put(h.right, key);
        if (isRed(h.right) && !isRed(h.left)) h = rotateLeft(h);
        if (isRed(h.left) && isRed(h.left.left)) h = rotateRight(h);
        if (isRed(h.left) && isRed(h.right)) flip(h);
        return h;
    }

    static String c(Node n) { return n.key + (isRed(n) ? "R" : "B"); }

    public static void main(String[] args) {
        Node root = null;
        for (int k = 1; k <= 3; k++) { root = put(root, k); root.color = BLACK; }
        System.out.println(c(root.left) + " " + c(root) + " " + c(root.right));
    }
}
