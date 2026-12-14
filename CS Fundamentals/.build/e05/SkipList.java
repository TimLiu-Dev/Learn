import java.util.*;

// Pugh's skip list: a sorted linked list plus "express lanes", each node's height chosen by coin flips.
public class SkipList {
    static final int MAX_LEVEL = 16;                          // Pugh: enough for 2^16 keys with p = 1/2

    static final class Node {
        final int key;
        final Node[] next;
        Node(int key, int height) { this.key = key; next = new Node[height]; }
    }

    private final Random rnd;
    private final Node head = new Node(Integer.MIN_VALUE, MAX_LEVEL);
    int level = 1;                                            // lanes in use
    long steps = 0;                                           // search-path length, summed over searches

    SkipList(Random rnd) { this.rnd = rnd; }

    private int randomLevel() {
        int lvl = 1;
        while (rnd.nextBoolean() && lvl < MAX_LEVEL) lvl++;   // heads: one lane higher
        return lvl;
    }

    boolean contains(int key) {
        Node x = head;
        for (int i = level - 1; i >= 0; i--) {                // start in the top lane
            while (x.next[i] != null && x.next[i].key < key) { x = x.next[i]; steps++; }   // move right
            steps++;                                          // drop down a lane
        }
        return x.next[0] != null && x.next[0].key == key;
    }

    void insert(int key) {
        Node[] update = new Node[MAX_LEVEL];                  // the last node before key, per lane
        Node x = head;
        for (int i = level - 1; i >= 0; i--) {
            while (x.next[i] != null && x.next[i].key < key) x = x.next[i];
            update[i] = x;
        }
        if (x.next[0] != null && x.next[0].key == key) return;   // already there
        int lvl = randomLevel();
        if (lvl > level) { for (int i = level; i < lvl; i++) update[i] = head; level = lvl; }
        Node node = new Node(key, lvl);
        for (int i = 0; i < lvl; i++) {                       // splice in, lane by lane
            node.next[i] = update[i].next[i];
            update[i].next[i] = node;
        }
    }

    List<List<Integer>> lanes() {
        List<List<Integer>> out = new ArrayList<>();
        for (int i = level - 1; i >= 0; i--) {
            List<Integer> lane = new ArrayList<>();
            for (Node x = head.next[i]; x != null; x = x.next[i]) lane.add(x.key);
            out.add(lane);
        }
        return out;
    }

    public static void main(String[] args) {
        SkipList small = new SkipList(new Random(5));
        for (int k = 1; k <= 16; k++) small.insert(k);        // sorted inserts: L20's worst case for a plain BST
        System.out.println("lanes after inserting 1..16 in order:");
        List<List<Integer>> lanes = small.lanes();
        for (int i = 0; i < lanes.size(); i++) {
            StringBuilder row = new StringBuilder("  L" + (small.level - i));
            for (int k = 1; k <= 16; k++) row.append(lanes.get(i).contains(k) ? String.format("%3d", k) : "  .");
            System.out.println(row);
        }

        System.out.println("n        avg search steps   2·lg n + 2");
        for (int n : new int[] {1_024, 4_096, 16_384, 65_536}) {
            SkipList list = new SkipList(new Random(5));
            for (int k = 0; k < n; k++) list.insert(k);
            for (int k = 0; k < n; k++) if (!list.contains(k)) throw new IllegalStateException("lost " + k);
            int lg = 31 - Integer.numberOfLeadingZeros(n);
            System.out.println(String.format("%-8d %16.1f   %10d", n, (double) list.steps / n, 2 * lg + 2));
            if (n == 65_536) {
                List<Integer> sizes = new ArrayList<>();
                for (List<Integer> lane : list.lanes().reversed()) sizes.add(lane.size());
                System.out.println("nodes per lane, bottom up: " + sizes);
            }
        }
    }
}
