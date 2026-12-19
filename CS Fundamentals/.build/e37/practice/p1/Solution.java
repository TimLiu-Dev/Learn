import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class Practice {
    record Block(int start, int size, boolean free) {}

    static class ListHeap {
        final List<Block> blocks = new ArrayList<>();   // address order, covering the whole heap
        private final boolean bestFit;
        ListHeap(int capacity, boolean bestFit) { this.bestFit = bestFit; blocks.add(new Block(0, capacity, true)); }

        int malloc(int n) {
            int need = (n + 15) / 16 * 16;
            int pick = -1;
            for (int i = 0; i < blocks.size(); i++) {
                Block b = blocks.get(i);
                if (!b.free() || b.size() < need) continue;
                if (pick == -1 || bestFit && b.size() < blocks.get(pick).size()) pick = i;
                if (!bestFit) break;
            }
            if (pick == -1) return -1;
            Block b = blocks.get(pick);
            blocks.set(pick, new Block(b.start(), need, false));
            if (b.size() > need) blocks.add(pick + 1, new Block(b.start() + need, b.size() - need, true));   // split
            return b.start();
        }

        void free(int start) {
            int i = 0;
            while (blocks.get(i).start() != start) i++;
            Block b = new Block(start, blocks.get(i).size(), true);
            if (i + 1 < blocks.size() && blocks.get(i + 1).free()) {                       // coalesce right
                b = new Block(b.start(), b.size() + blocks.get(i + 1).size(), true);
                blocks.remove(i + 1);
            }
            if (i > 0 && blocks.get(i - 1).free()) {                                       // coalesce left
                b = new Block(blocks.get(i - 1).start(), blocks.get(i - 1).size() + b.size(), true);
                blocks.remove(i);
                i--;
            }
            blocks.set(i, b);
        }

        String map() {
            StringBuilder sb = new StringBuilder();
            for (Block b : blocks) sb.append("[").append(b.free() ? "F " : "A ").append(b.size()).append("]");
            return sb.toString();
        }
    }

    // CHECKS
    public static void main(String[] args) {
        check("round up and split", "0 16 [A 16][A 16][F 96]", () -> { var h = new ListHeap(128, false); return h.malloc(10) + " " + h.malloc(16) + " " + h.map(); });
        check("exact fit, then full", "[A 64] -1", () -> { var h = new ListHeap(64, false); h.malloc(64); return h.map() + " " + h.malloc(1); });
        check("merge both sides", "[F 96]", () -> { var h = new ListHeap(96, false); int a = h.malloc(32), b = h.malloc(32), c = h.malloc(32); h.free(a); h.free(c); h.free(b); return h.map(); });
        check("merge left", "[F 64][A 32][F 32]", () -> { var h = new ListHeap(128, false); int a = h.malloc(32), b = h.malloc(32); h.malloc(32); h.free(a); h.free(b); return h.map(); });
        check("first fit vs best fit", "0 80", () -> {
            int[] got = new int[2];
            for (int k = 0; k < 2; k++) {
                var h = new ListHeap(256, k == 1); int a = h.malloc(64); h.malloc(16); int b = h.malloc(32); h.malloc(16);
                h.free(a); h.free(b); got[k] = h.malloc(20);
            }
            return got[0] + " " + got[1];
        });
        check("fragmented", -1, () -> { var h = new ListHeap(96, false); int a = h.malloc(32); h.malloc(32); int c = h.malloc(32); h.free(a); h.free(c); return h.malloc(48); });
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
