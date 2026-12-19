import java.util.ArrayList;
import java.util.List;

public class NoFree {
    public static void main(String[] args) {
        // 1. Overflow: every array access is checked
        int[] a = new int[4];
        try {
            for (int i = 0; i <= 4; i++) a[i] = i;     // the same <= bug as bugs.c
        } catch (ArrayIndexOutOfBoundsException e) {
            System.out.println("overflow: " + e.getMessage());
        }

        // 2. Use after free: there's no free. While you can reach an object, it stays alive.
        String name = "Ada";
        String kept = name;
        name = null;                                    // the nearest thing to free(): drop one reference
        System.out.println("still alive: " + kept);

        // 3. Double free: nothing to call twice. 4. Leaks: only of objects you still reach (L24).
        List<byte[]> cache = new ArrayList<>();
        for (int i = 0; i < 3; i++) cache.add(new byte[100]);
        System.out.println("reachable, so never collected: " + cache.size() + " buffers");

        // 5. Signed overflow is defined: it wraps
        int x = Integer.MAX_VALUE;
        System.out.println("x + 1 > x is " + (x + 1 > x) + "; x + 1 = " + (x + 1));
        try {
            Math.addExact(x, 1);
        } catch (ArithmeticException e) {
            System.out.println(e);
        }
    }
}
