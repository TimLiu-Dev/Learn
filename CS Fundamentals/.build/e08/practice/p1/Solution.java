import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class Practice {
    record Node(int key, Node left, Node right) {}

    static Node insert(Node n, int key) {
        if (n == null) return new Node(key, null, null);
        if (key < n.key()) {
            Node left = insert(n.left(), key);
            return left == n.left() ? n : new Node(n.key(), left, n.right());     // share the right subtree
        }
        if (key > n.key()) {
            Node right = insert(n.right(), key);
            return right == n.right() ? n : new Node(n.key(), n.left(), right);   // share the left subtree
        }
        return n;                                                                         // already present: share everything
    }

    static List<Integer> keys(Node n) {
        List<Integer> out = new ArrayList<>();
        if (n != null) { out.addAll(keys(n.left())); out.add(n.key()); out.addAll(keys(n.right())); }
        return out;
    }

    // CHECKS
    static Node build(int... ks) { Node r = null; for (int k : ks) r = insert(r, k); return r; }

    public static void main(String[] args) {
        check("the old version does not have the new key", List.of(30, 50, 70), () -> { Node v1 = build(50, 30, 70); insert(v1, 40); return keys(v1); });
        check("the new version has the key", List.of(30, 40, 50, 70), () -> keys(insert(build(50, 30, 70), 40)));
        check("the untouched subtree is shared, not copied", true, () -> { Node v1 = build(50, 30, 70, 60, 80); Node v2 = insert(v1, 20); return v1 != v2 && v1.right() == v2.right(); });
        check("only the path is new", true, () -> {
            Node v1 = build(50, 30, 70, 20, 40, 60, 80), v2 = insert(v1, 45);
            return v1.left().left() == v2.left().left() && v1.left().right() != v2.left().right() && v1.right() == v2.right();
        });
        check("inserting a key that is already there changes nothing", true, () -> { Node v1 = build(50, 30, 70); return insert(v1, 30) == v1; });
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
