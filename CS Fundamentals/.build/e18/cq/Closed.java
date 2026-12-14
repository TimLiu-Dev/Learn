import java.lang.foreign.Arena;
import java.lang.foreign.MemorySegment;
import static java.lang.foreign.ValueLayout.JAVA_INT;

public class Closed {
    public static void main(String[] args) {
        MemorySegment s;
        try (Arena arena = Arena.ofConfined()) {
            s = arena.allocate(JAVA_INT, 4);
            s.setAtIndex(JAVA_INT, 3, 7);
            System.out.print(s.byteSize() + " ");
        }
        try {
            System.out.println(s.getAtIndex(JAVA_INT, 3));
        } catch (IllegalStateException e) {
            System.out.println("closed");
        }
    }
}
