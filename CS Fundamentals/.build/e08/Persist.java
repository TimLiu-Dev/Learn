import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Random;
import java.util.Set;

public class Persist {
    // An immutable singly linked list: a cons list.
    sealed interface PList<T> permits Nil, Cons {}
    record Nil<T>() implements PList<T> {}
    record Cons<T>(T head, PList<T> tail) implements PList<T> {}

    @SuppressWarnings("rawtypes") static final Nil NIL = new Nil();
    @SuppressWarnings("unchecked") static <T> PList<T> nil() { return (PList<T>) NIL; }   // one shared empty list

    static <T> PList<T> prepend(PList<T> list, T x) { return new Cons<>(x, list); }   // O(1): the old list becomes the tail
    static <T> List<T> toList(PList<T> list) {
        List<T> out = new ArrayList<>();
        for (PList<T> cur = list; cur instanceof Cons<T> cell; cur = cell.tail()) out.add(cell.head());
        return out;
    }

    // A persistent BST: insert copies the nodes on the search path and shares everything else.
    record Node(int key, Node left, Node right) {}

    static Node insert(Node n, int key) {
        if (n == null) return new Node(key, null, null);
        if (key < n.key()) return new Node(n.key(), insert(n.left(), key), n.right());   // the right subtree is shared
        if (key > n.key()) return new Node(n.key(), n.left(), insert(n.right(), key));   // the left subtree is shared
        return n;                                                                         // already there: nothing to copy
    }

    static boolean contains(Node n, int key) {
        while (n != null) {
            if (key == n.key()) return true;
            n = key < n.key() ? n.left() : n.right();
        }
        return false;
    }

    // Every node object reachable from a root, compared by identity (==), not by key.
    static Set<Node> nodes(Node n, Set<Node> into) {
        if (n != null) { into.add(n); nodes(n.left(), into); nodes(n.right(), into); }
        return into;
    }
    static Set<Node> nodes(Node n) { return nodes(n, Collections.newSetFromMap(new IdentityHashMap<>())); }

    public static void main(String[] args) {
        PList<Integer> a = prepend(prepend(prepend(nil(), 1), 2), 3);
        PList<Integer> b = prepend(a, 4);
        PList<Integer> c = prepend(a, 5);
        System.out.println("a=" + toList(a) + " b=" + toList(b) + " c=" + toList(c));
        System.out.println("b's tail is a: " + (((Cons<Integer>) b).tail() == a) + ", c's tail is a: " + (((Cons<Integer>) c).tail() == a));

        Random rnd = new Random(42);
        Node v1 = null;
        for (int i = 0; i < 100_000; i++) v1 = insert(v1, rnd.nextInt(1_000_000));
        Node v2 = insert(v1, -1);                                  // a new smallest key
        Set<Node> old = nodes(v1), fresh = nodes(v2);
        long shared = fresh.stream().filter(old::contains).count();
        System.out.println("v1 has " + old.size() + " nodes, v2 has " + fresh.size() + " nodes");
        System.out.println("v2 made " + (fresh.size() - shared) + " new nodes and shares " + shared + " with v1");
        System.out.println("v1 contains -1: " + contains(v1, -1) + "; v2 contains -1: " + contains(v2, -1));
    }
}
