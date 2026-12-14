import java.util.*;

public class Practice {
    // The clock algorithm: frames in a circle, one use bit per frame, and a hand.
    static int clockFaults(List<Integer> refs, int frames) {
        int[] page = new int[frames];
        Arrays.fill(page, -1);                           // -1 = empty frame
        boolean[] use = new boolean[frames];
        int hand = 0, faults = 0;
        for (int p : refs) {
            int slot = -1;
            for (int s = 0; s < frames; s++) if (page[s] == p) slot = s;
            if (slot >= 0) { use[slot] = true; continue; }   // hit: recently used
            faults++;
            while (use[hand]) {                              // second chance: clear the bit, move on
                use[hand] = false;
                hand = (hand + 1) % frames;
            }
            page[hand] = p;                                  // an empty frame or the victim
            use[hand] = true;
            hand = (hand + 1) % frames;
        }
        return faults;
    }

    // CHECKS
    public static void main(String[] args) {
        check("OSTEP chapter 22 stream with three frames", 7, () -> clockFaults(List.of(0, 1, 2, 0, 1, 3, 0, 3, 1, 2, 1), 3));
        check("a recently used page gets a second chance", 5, () -> clockFaults(List.of(1, 2, 3, 4, 2, 5, 2), 3));
        check("with room for every page only cold misses fault", 3, () -> clockFaults(List.of(1, 2, 1, 2, 3, 3, 1), 5));
        check("clock is not immune to Belady's anomaly (3 frames)", 9, () -> clockFaults(List.of(1, 2, 3, 4, 1, 2, 5, 1, 2, 3, 4, 5), 3));
        check("clock is not immune to Belady's anomaly (4 frames)", 10, () -> clockFaults(List.of(1, 2, 3, 4, 1, 2, 5, 1, 2, 3, 4, 5), 4));
        check("one frame faults on every change of page", 4, () -> clockFaults(List.of(7, 7, 8, 7, 7, 9), 1));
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
