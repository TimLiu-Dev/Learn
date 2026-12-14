import java.util.Objects;

public class Practice {
    record Seg(long offset, long size) { }

    static class ModelArena {
        private long used = 0;         // bytes handed out so far, including alignment padding
        private boolean alive = true;

        long used() { return used; }
        boolean alive() { return alive; }

        // align is a power of two, so align - 1 is a mask of the low bits (L48)
        long alignUp(long n, long align) {
            return (n + align - 1) & ~(align - 1);
        }

        Seg allocate(long size, long align) {
            if (align <= 0 || Long.bitCount(align) != 1) {
                throw new IllegalArgumentException("alignment must be a power of two: " + align);
            }
            ensureAlive();
            long offset = alignUp(used, align);
            used = offset + size;
            return new Seg(offset, size);
        }

        void checkAccess(Seg seg, long offset, long width) {
            ensureAlive();                                   // lifetime first, like the real API
            if (offset < 0 || offset + width > seg.size()) {
                throw new IndexOutOfBoundsException("[" + offset + ", " + (offset + width) + ") is outside a " + seg.size() + "-byte segment");
            }
        }

        void close() {
            ensureAlive();
            alive = false;
        }

        private void ensureAlive() {
            if (!alive) throw new IllegalStateException("Already closed");
        }
    }

    // CHECKS
    public static void main(String[] args) {
        check("alignUp(5, 8)", 8L, () -> new ModelArena().alignUp(5, 8));
        check("alignUp(16, 8)", 16L, () -> new ModelArena().alignUp(16, 8));
        check("alignUp(17, 16)", 32L, () -> new ModelArena().alignUp(17, 16));
        check("a long after one byte starts at offset 8", 8L, () -> {
            var a = new ModelArena(); a.allocate(1, 1); return a.allocate(8, 8).offset();
        });
        check("1 byte + 7 padding + 8 = 16 used", 16L, () -> {
            var a = new ModelArena(); a.allocate(1, 1); a.allocate(8, 8); return a.used();
        });
        check("alignment 6 is refused", "IllegalArgumentException", () -> thrown(() -> new ModelArena().allocate(4, 6)));
        check("the last int of an 8-byte segment is fine", "ok", () -> {
            var a = new ModelArena(); var s = a.allocate(8, 4); a.checkAccess(s, 4, 4); return "ok";
        });
        check("4 bytes at offset 7 run off the end", "IndexOutOfBoundsException", () -> {
            var a = new ModelArena(); var s = a.allocate(8, 4); return thrown(() -> a.checkAccess(s, 7, 4));
        });
        check("access after close", "IllegalStateException: Already closed", () -> {
            var a = new ModelArena(); var s = a.allocate(8, 4); a.close();
            return thrown(() -> a.checkAccess(s, 0, 4));
        });
        check("closing twice", "IllegalStateException: Already closed", () -> {
            var a = new ModelArena(); a.close(); return thrown(a::close);
        });
    }

    interface Action { void run(); }

    static String thrown(Action action) {
        try { action.run(); return "nothing thrown"; }
        catch (IllegalStateException e) { return "IllegalStateException: " + e.getMessage(); }
        catch (RuntimeException e) { return e.getClass().getSimpleName(); }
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
