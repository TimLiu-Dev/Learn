import java.lang.invoke.MethodHandles;
import java.lang.invoke.VarHandle;
import java.util.concurrent.CyclicBarrier;

public class MessagePassing {
    static final class Cell { int x, y; }
    static final VarHandle X, Y;
    static {
        try {
            X = MethodHandles.lookup().findVarHandle(Cell.class, "x", int.class);
            Y = MethodHandles.lookup().findVarHandle(Cell.class, "y", int.class);
        } catch (ReflectiveOperationException e) { throw new ExceptionInInitializerError(e); }
    }

    // The writer sets x, then y. The reader reads y, then x. Seeing y == 1 but x == 0 means the order broke.
    static long broken(String mode, Cell[] cells) throws Exception {
        CyclicBarrier go = new CyclicBarrier(2);
        long[] count = {0};
        Thread writer = new Thread(() -> {
            await(go);
            for (Cell c : cells) switch (mode) {
                case "plain" -> { c.x = 1; c.y = 1; }
                case "opaque" -> { X.setOpaque(c, 1); Y.setOpaque(c, 1); }
                default -> { c.x = 1; Y.setRelease(c, 1); }            // release: earlier writes stay before it
            }
        });
        Thread reader = new Thread(() -> {
            await(go);
            long n = 0;
            for (Cell c : cells) {
                int y, x;
                switch (mode) {
                    case "plain" -> { y = c.y; x = c.x; }
                    case "opaque" -> { y = (int) Y.getOpaque(c); x = (int) X.getOpaque(c); }
                    default -> { y = (int) Y.getAcquire(c); x = c.x; }   // acquire: later reads stay after it
                }
                if (y == 1 && x == 0) n++;
            }
            count[0] = n;
        });
        writer.start(); reader.start(); writer.join(); reader.join();
        return count[0];
    }

    static void await(CyclicBarrier b) {
        try { b.await(); } catch (Exception e) { throw new RuntimeException(e); }
    }

    public static void main(String[] args) throws Exception {
        for (String mode : new String[] {"plain", "opaque", "release/acquire"}) {
            long total = 0;
            for (int round = 0; round < 40; round++) {
                Cell[] cells = new Cell[1_000_000];
                for (int i = 0; i < cells.length; i++) cells[i] = new Cell();
                total += broken(mode, cells);
            }
            System.out.printf("%-16s y=1 but x=0 seen %d times in 40,000,000 tries%n", mode + ":", total);
        }
    }
}
