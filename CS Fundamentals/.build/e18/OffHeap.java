import java.lang.foreign.*;

public class OffHeap {
    public static void main(String[] args) {
        MemorySegment leaked;
        try (Arena arena = Arena.ofConfined()) {
            // 1,000 ints = 4,000 bytes outside the Java heap
            MemorySegment ints = arena.allocate(ValueLayout.JAVA_INT, 1_000);
            for (int i = 0; i < 1_000; i++) {
                ints.setAtIndex(ValueLayout.JAVA_INT, i, i * i);
            }
            System.out.println("bytes: " + ints.byteSize());
            System.out.println("ints[999]: " + ints.getAtIndex(ValueLayout.JAVA_INT, 999));
            try {
                ints.getAtIndex(ValueLayout.JAVA_INT, 1_000);   // one past the end
            } catch (IndexOutOfBoundsException e) {
                System.out.println("out of bounds: " + e.getClass().getSimpleName());
            }
            leaked = ints;
        }   // arena.close(): the 4,000 bytes are freed here, not "some time later"
        System.out.println("alive after close? " + leaked.scope().isAlive());
        try {
            leaked.getAtIndex(ValueLayout.JAVA_INT, 0);
        } catch (IllegalStateException e) {
            System.out.println("use after free: " + e.getMessage());
        }
    }
}
