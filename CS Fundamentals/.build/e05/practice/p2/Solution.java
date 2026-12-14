import java.util.*;

public class Practice {
    static final class Node {
        final int key;
        final Node[] next;
        Node(int key, int height) { this.key = key; next = new Node[height]; }
    }

    static final class SkipList {
        final int maxLevel = 16;
        final Random rnd;
        final Node head = new Node(Integer.MIN_VALUE, maxLevel);
        int level = 1;                                    // lanes in use: 0..level-1

        SkipList(Random rnd) { this.rnd = rnd; }

        int randomLevel() {
            int lvl = 1;
            while (rnd.nextBoolean() && lvl < maxLevel) lvl++;
            return lvl;
        }

        boolean contains(int key) {
            Node x = head;
            for (int i = level - 1; i >= 0; i--)
                while (x.next[i] != null && x.next[i].key < key) x = x.next[i];
            return x.next[0] != null && x.next[0].key == key;    // x is the last node before key
        }

        void insert(int key) {
            Node[] update = new Node[maxLevel];
            Node x = head;
            for (int i = level - 1; i >= 0; i--) {
                while (x.next[i] != null && x.next[i].key < key) x = x.next[i];
                update[i] = x;                                    // the last node before key in lane i
            }
            if (x.next[0] != null && x.next[0].key == key) return;   // already there
            int lvl = randomLevel();
            if (lvl > level) { for (int i = level; i < lvl; i++) update[i] = head; level = lvl; }
            Node node = new Node(key, lvl);
            for (int i = 0; i < lvl; i++) { node.next[i] = update[i].next[i]; update[i].next[i] = node; }
        }

        List<Integer> keys() {
            List<Integer> out = new ArrayList<>();
            for (Node x = head.next[0]; x != null; x = x.next[0]) out.add(x.key);
            return out;
        }

        List<Integer> laneSizes() {
            List<Integer> out = new ArrayList<>();
            for (int i = 0; i < level; i++) {
                int n = 0;
                for (Node x = head.next[i]; x != null; x = x.next[i]) n++;
                out.add(n);
            }
            return out;
        }
    }

    // CHECKS
    public static void main(String[] args) {
        check("an empty list contains nothing", false, () -> new SkipList(new Random(5)).contains(3));
        check("finds what was inserted and nothing else", List.of(true, true, true, false, false), () -> {
            SkipList s = new SkipList(new Random(5));
            for (int k : new int[] {30, 10, 20}) s.insert(k);
            return List.of(s.contains(10), s.contains(20), s.contains(30), s.contains(15), s.contains(31));
        });
        check("duplicates are ignored and the bottom lane is sorted", List.of(1, 3, 4, 5), () -> {
            SkipList s = new SkipList(new Random(5));
            for (int k : new int[] {5, 3, 5, 1, 3, 4}) s.insert(k);
            return s.keys();
        });
        check("agrees with TreeSet on 3000 random operations", "all agree", () -> {
            Random rnd = new Random(5);
            SkipList s = new SkipList(new Random(7));
            TreeSet<Integer> oracle = new TreeSet<>();
            for (int t = 0; t < 3000; t++) {
                int k = rnd.nextInt(500);
                if (rnd.nextBoolean()) { s.insert(k); oracle.add(k); }
                else if (oracle.contains(k) != s.contains(k)) return "operation " + t + ": contains(" + k + ")";
            }
            return new ArrayList<>(oracle).equals(s.keys()) ? "all agree" : "keys differ: " + s.keys();
        });
        check("about half the keys reach lane 2", true, () -> {
            SkipList s = new SkipList(new Random(5));
            for (int k = 0; k < 1000; k++) s.insert(k);
            List<Integer> sizes = s.laneSizes();
            return sizes.size() >= 2 && sizes.get(1) >= 400 && sizes.get(1) <= 600;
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
