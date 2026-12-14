import java.lang.foreign.Arena;
import java.lang.foreign.MemorySegment;
import java.lang.foreign.ValueLayout;
import java.nio.ByteOrder;
import java.util.Arrays;
import jdk.incubator.vector.IntVector;
import jdk.incubator.vector.VectorOperators;
import jdk.incubator.vector.VectorSpecies;

public class RingFinal {
    static final VectorSpecies<Integer> I = IntVector.SPECIES_PREFERRED;

    /** A ring of ints that lives outside the Java heap. Single-threaded. */
    static final class OffHeapRing {
        private final MemorySegment slots;
        private final long mask;
        private long head, tail;                    // ever-growing counters; slot = counter & mask

        OffHeapRing(Arena arena, int capacity) {
            if (Integer.bitCount(capacity) != 1) throw new IllegalArgumentException("capacity must be a power of two");
            slots = arena.allocate(ValueLayout.JAVA_INT, capacity);   // zeroed, 4-byte aligned
            mask = capacity - 1;
        }

        long capacity() { return mask + 1; }
        long size()     { return tail - head; }

        boolean offer(int value) {
            if (size() == capacity()) return false;
            slots.setAtIndex(ValueLayout.JAVA_INT, tail++ & mask, value);
            return true;
        }

        int poll() {
            if (size() == 0) throw new IllegalStateException("empty");
            return slots.getAtIndex(ValueLayout.JAVA_INT, head++ & mask);
        }

        /** Sum of every slot, wrapping on overflow: the same in any order, because int + is associative. */
        int checksumScalar() {
            int sum = 0;
            for (long i = 0; i < capacity(); i++) sum += slots.getAtIndex(ValueLayout.JAVA_INT, i);
            return sum;
        }

        int checksumVector() {
            var acc = IntVector.zero(I);
            long bytes = slots.byteSize(), step = I.vectorByteSize(), offset = 0;
            for (; offset + step <= bytes; offset += step) {
                acc = acc.add(IntVector.fromMemorySegment(I, slots, offset, ByteOrder.nativeOrder()));
            }
            int sum = acc.reduceLanes(VectorOperators.ADD);
            for (; offset < bytes; offset += 4) sum += slots.get(ValueLayout.JAVA_INT, offset);
            return sum;
        }
    }

    interface IntWork { int run(); }

    static double medianMicros(IntWork w) {
        long[] t = new long[21];
        int sink = 0;
        for (int round = -20; round < 21; round++) {           // 20 warm-up rounds
            long start = System.nanoTime();
            sink += w.run();
            if (round >= 0) t[round] = System.nanoTime() - start;
        }
        if (sink == 42) System.out.println();
        Arrays.sort(t);
        return t[10] / 1000.0;
    }

    public static void main(String[] args) {
        System.out.println("int lanes: " + I.length());
        MemorySegment escaped;
        try (Arena arena = Arena.ofConfined()) {
            var ring = new OffHeapRing(arena, 1 << 20);           // 4 MiB off-heap
            for (int i = 0; i < 3; i++) ring.offer(i);
            System.out.println("poll: " + ring.poll() + ", " + ring.poll() + "; size " + ring.size());
            int written = 0;
            while (ring.offer(written)) written++;                // fill, wrapping past the end
            System.out.println("full after " + written + " more offers; size " + ring.size());
            int s = ring.checksumScalar(), v = ring.checksumVector();
            System.out.println("checksum scalar " + s + ", vector " + v + ", equal " + (s == v));
            System.out.printf("checksum scalar %.0f µs, vector %.0f µs (median of 21 after warm-up)%n",
                medianMicros(ring::checksumScalar), medianMicros(ring::checksumVector));
            escaped = ring.slots;
        }
        try {
            escaped.get(ValueLayout.JAVA_INT, 0);
        } catch (IllegalStateException e) {
            System.out.println("after close: " + e.getMessage());
        }
    }
}
