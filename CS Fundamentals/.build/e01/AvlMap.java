import java.util.*;

// A SortedMap-like AVL map: put, get, remove, size, firstKey, lastKey, floorKey, ceilingKey, keys.
public class AvlMap<K extends Comparable<K>, V> {
    private static final class Node<K, V> {
        final K key;
        V value;
        Node<K, V> left, right;
        int height = 1;
        Node(K key, V value) { this.key = key; this.value = value; }
    }

    private Node<K, V> root;
    private int size;
    private V old;                                          // set by put/remove: the previous value

    public int size() { return size; }
    private int h(Node<K, V> n) { return n == null ? 0 : n.height; }
    private void update(Node<K, V> n) { n.height = 1 + Math.max(h(n.left), h(n.right)); }
    private int balance(Node<K, V> n) { return h(n.left) - h(n.right); }

    private Node<K, V> rotateRight(Node<K, V> y) {
        Node<K, V> x = y.left; y.left = x.right; x.right = y; update(y); update(x); return x;
    }
    private Node<K, V> rotateLeft(Node<K, V> x) {
        Node<K, V> y = x.right; x.right = y.left; y.left = x; update(x); update(y); return y;
    }
    private Node<K, V> rebalance(Node<K, V> n) {
        update(n);
        int b = balance(n);
        if (b > 1) {
            if (balance(n.left) < 0) n.left = rotateLeft(n.left);       // LR becomes LL
            return rotateRight(n);
        }
        if (b < -1) {
            if (balance(n.right) > 0) n.right = rotateRight(n.right);   // RL becomes RR
            return rotateLeft(n);
        }
        return n;
    }

    public V get(K key) {
        Node<K, V> n = root;
        while (n != null) {
            int c = key.compareTo(n.key);
            if (c == 0) return n.value;
            n = c < 0 ? n.left : n.right;
        }
        return null;
    }
    public boolean containsKey(K key) { return get(key) != null; }   // values are non-null in this map

    /** Returns the previous value, or null, like Map.put. */
    public V put(K key, V value) { old = null; root = put(root, key, value); return old; }
    private Node<K, V> put(Node<K, V> n, K key, V value) {
        if (n == null) { size++; return new Node<>(key, value); }
        int c = key.compareTo(n.key);
        if (c < 0) n.left = put(n.left, key, value);
        else if (c > 0) n.right = put(n.right, key, value);
        else { old = n.value; n.value = value; return n; }
        return rebalance(n);
    }

    /** Returns the removed value, or null, like Map.remove. */
    public V remove(K key) { old = null; root = remove(root, key); return old; }
    private Node<K, V> removeMin(Node<K, V> n) {
        if (n.left == null) return n.right;
        n.left = removeMin(n.left);
        return rebalance(n);
    }
    private Node<K, V> remove(Node<K, V> n, K key) {
        if (n == null) return null;
        int c = key.compareTo(n.key);
        Node<K, V> top = n;
        if (c < 0) n.left = remove(n.left, key);
        else if (c > 0) n.right = remove(n.right, key);
        else {
            old = n.value; size--;
            if (n.left == null) return n.right;
            if (n.right == null) return n.left;
            Node<K, V> m = n.right;                             // successor: smallest key on the right
            while (m.left != null) m = m.left;
            m.right = removeMin(n.right);
            m.left = n.left;
            top = m;
        }
        return rebalance(top);
    }

    public K firstKey() {
        if (root == null) throw new NoSuchElementException();
        Node<K, V> n = root; while (n.left != null) n = n.left; return n.key;
    }
    public K lastKey() {
        if (root == null) throw new NoSuchElementException();
        Node<K, V> n = root; while (n.right != null) n = n.right; return n.key;
    }
    /** Greatest key <= key, or null. */
    public K floorKey(K key) {
        Node<K, V> n = root; K best = null;
        while (n != null) {
            int c = key.compareTo(n.key);
            if (c == 0) return n.key;
            if (c < 0) n = n.left; else { best = n.key; n = n.right; }
        }
        return best;
    }
    /** Least key >= key, or null. */
    public K ceilingKey(K key) {
        Node<K, V> n = root; K best = null;
        while (n != null) {
            int c = key.compareTo(n.key);
            if (c == 0) return n.key;
            if (c > 0) n = n.right; else { best = n.key; n = n.left; }
        }
        return best;
    }

    public List<K> keys() { List<K> out = new ArrayList<>(); walk(root, out); return out; }
    private void walk(Node<K, V> n, List<K> out) { if (n != null) { walk(n.left, out); out.add(n.key); walk(n.right, out); } }
    public int height() { return h(root); }

    /** Invariant checker: order, stored heights, AVL balance, and size. */
    public void verify() {
        int[] count = {0};
        verify(root, null, null, count);
        if (count[0] != size) throw new IllegalStateException("size says " + size + ", tree has " + count[0]);
    }
    private int verify(Node<K, V> n, K lo, K hi, int[] count) {
        if (n == null) return 0;
        count[0]++;
        if ((lo != null && n.key.compareTo(lo) <= 0) || (hi != null && n.key.compareTo(hi) >= 0))
            throw new IllegalStateException("order broken at " + n.key);
        int hl = verify(n.left, lo, n.key, count), hr = verify(n.right, n.key, hi, count);
        if (n.height != 1 + Math.max(hl, hr)) throw new IllegalStateException("stale height at " + n.key);
        if (Math.abs(hl - hr) > 1) throw new IllegalStateException("unbalanced at " + n.key);
        return n.height;
    }

    static void check(boolean ok, String what) { if (!ok) throw new IllegalStateException(what); }

    // Randomized differential test: the same random operations on AvlMap and java.util.TreeMap must agree.
    public static void main(String[] args) {
        Random rnd = new Random(2026);
        AvlMap<Integer, String> mine = new AvlMap<>();
        TreeMap<Integer, String> ref = new TreeMap<>();
        int ops = 200_000, checks = 0;
        for (int i = 1; i <= ops; i++) {
            int k = rnd.nextInt(1_000);                        // small key range: plenty of updates and hits
            switch (rnd.nextInt(4)) {
                case 0, 1 -> check(Objects.equals(mine.put(k, "v" + i), ref.put(k, "v" + i)), "put(" + k + ") differs at op " + i);
                case 2 -> check(Objects.equals(mine.remove(k), ref.remove(k)), "remove(" + k + ") differs at op " + i);
                default -> {
                    check(Objects.equals(mine.get(k), ref.get(k)), "get(" + k + ") differs at op " + i);
                    check(Objects.equals(mine.floorKey(k), ref.floorKey(k)), "floorKey(" + k + ") differs at op " + i);
                    check(Objects.equals(mine.ceilingKey(k), ref.ceilingKey(k)), "ceilingKey(" + k + ") differs at op " + i);
                }
            }
            check(mine.size() == ref.size(), "size differs at op " + i);
            if (i % 1_000 == 0) {
                mine.verify(); checks++;
                if (!ref.isEmpty()) check(mine.firstKey().equals(ref.firstKey()) && mine.lastKey().equals(ref.lastKey()), "ends differ");
                check(mine.keys().equals(new ArrayList<>(ref.keySet())), "key order differs at op " + i);
            }
        }
        System.out.println(ops + " random ops agree with TreeMap; invariants checked " + checks + " times");
        System.out.println("final size " + mine.size() + ", height " + mine.height() + ", first " + mine.firstKey() + ", last " + mine.lastKey());
    }
}
