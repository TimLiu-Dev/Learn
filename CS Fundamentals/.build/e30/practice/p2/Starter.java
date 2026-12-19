import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;

public class Practice {
    static class HeapError extends RuntimeException {
        HeapError(String message) { super(message); }
    }

    static class Block {
        final int size; boolean live = true;
        Block(int size) { this.size = size; }
    }

    static class Heap {
        final byte[] memory;
        final TreeMap<Integer, Block> blocks = new TreeMap<>();   // start address -> block, in address order
        int top = 8;                                              // next never-used address; 0..7 is the NULL page
        Heap(int capacity) { memory = new byte[capacity]; }

        int malloc(int n) {
            throw new UnsupportedOperationException("TODO: reuse the first freed block that fits, else bump top; 0 if no room");
        }

        void free(int p) {
            throw new UnsupportedOperationException("TODO: 0: nothing; unknown: invalid free; already freed: double free");
        }

        void store(int p, int offset, byte value) {
            throw new UnsupportedOperationException("TODO: check the block is live and the offset is inside it");
        }

        byte load(int p, int offset) {
            throw new UnsupportedOperationException("TODO: the same checks, then read");
        }
    }

    // CHECKS
    public static void main(String[] args) {
        check("blocks start at 8, side by side", "8 12", () -> { var h = new Heap(64); return h.malloc(4) + " " + h.malloc(10); });
        check("one past the end", "heap-buffer-overflow", () -> { var h = new Heap(64); int p = h.malloc(4); return thrown(() -> h.store(p, 4, (byte) 1)); });
        check("use after free", "use after free", () -> { var h = new Heap(64); int p = h.malloc(8); h.free(p); return thrown(() -> h.load(p, 0)); });
        check("double free", "double free", () -> { var h = new Heap(64); int p = h.malloc(8); h.free(0); h.free(p); return thrown(() -> h.free(p)); });
        check("invalid free", "invalid free", () -> { var h = new Heap(64); int p = h.malloc(8); return thrown(() -> h.free(p + 1)); });
        check("reuse makes a stale pointer look valid", "8 7", () -> {
            var h = new Heap(64); int p = h.malloc(8); h.malloc(4); h.free(p);
            int q = h.malloc(6); h.store(q, 0, (byte) 7); return q + " " + h.load(p, 0);
        });
        check("NULL when full", 0, () -> { var h = new Heap(16); h.malloc(8); return h.malloc(1); });
    }

    interface Action { void run(); }

    static String thrown(Action action) {
        try { action.run(); return "nothing thrown"; }
        catch (HeapError e) { return e.getMessage(); }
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
