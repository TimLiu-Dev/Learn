import java.util.*;
import java.util.concurrent.ConcurrentSkipListSet;

// remove and ceiling for the skip list, checked against the JDK's own skip list.
public class SkipOps {
    static final class SkipSet {
        static final class Node {
            final int key;
            final Node[] next;
            Node(int key, int height) { this.key = key; next = new Node[height]; }
        }
        static final int MAX_LEVEL = 16;
        final Random rnd;
        final Node head = new Node(Integer.MIN_VALUE, MAX_LEVEL);
        int level = 1;

        SkipSet(Random rnd) { this.rnd = rnd; }

        // The last node before key in every lane: what add and remove both need.
        Node[] before(int key) {
            Node[] update = new Node[MAX_LEVEL];
            Arrays.fill(update, head);
            Node x = head;
            for (int i = level - 1; i >= 0; i--) {
                while (x.next[i] != null && x.next[i].key < key) x = x.next[i];
                update[i] = x;
            }
            return update;
        }

        boolean add(int key) {
            Node[] update = before(key);
            if (update[0].next[0] != null && update[0].next[0].key == key) return false;
            int lvl = 1;
            while (rnd.nextBoolean() && lvl < MAX_LEVEL) lvl++;
            if (lvl > level) level = lvl;                     // update[] already holds head up there
            Node node = new Node(key, lvl);
            for (int i = 0; i < lvl; i++) { node.next[i] = update[i].next[i]; update[i].next[i] = node; }
            return true;
        }

        boolean remove(int key) {
            Node[] update = before(key);
            Node x = update[0].next[0];
            if (x == null || x.key != key) return false;
            for (int i = 0; i < x.next.length; i++) update[i].next[i] = x.next[i];   // unlink from every lane it's in
            while (level > 1 && head.next[level - 1] == null) level--;               // drop empty top lanes
            return true;
        }

        Integer ceiling(int key) {                            // smallest key >= key
            Node x = before(key)[0].next[0];
            return x == null ? null : x.key;
        }
    }

    public static void main(String[] args) {
        Random rnd = new Random(5);
        SkipSet mine = new SkipSet(rnd);
        ConcurrentSkipListSet<Integer> jdk = new ConcurrentSkipListSet<>();
        int mismatches = 0;
        for (int t = 0; t < 100_000; t++) {
            int k = rnd.nextInt(1_000);
            boolean same = switch (rnd.nextInt(3)) {
                case 0 -> mine.add(k) == jdk.add(k);
                case 1 -> mine.remove(k) == jdk.remove(k);
                default -> Objects.equals(mine.ceiling(k), jdk.ceiling(k));
            };
            if (!same) mismatches++;
        }
        System.out.println("100000 random add/remove/ceiling calls, mismatches with ConcurrentSkipListSet: " + mismatches);
        System.out.println("size " + jdk.size() + ", first " + jdk.first() + ", ceiling(500) = " + mine.ceiling(500) + " and " + jdk.ceiling(500));
    }
}
