import java.util.Objects;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

public class Practice {
    // Takes `amount` out only if there is enough. Returns true if it did. Must be safe for many threads at once.
    static boolean withdraw(AtomicLong balance, long amount) {
        while (true) {
            long old = balance.get();
            if (old < amount) return false;                     // decided from the same value we CAS against
            if (balance.compareAndSet(old, old - amount)) return true;
            // another thread changed the balance between our read and our CAS: try again
        }
    }

    // CHECKS
    public static void main(String[] args) {
        check("a withdrawal that fits succeeds", "true 70", () -> { AtomicLong b = new AtomicLong(100); return withdraw(b, 30) + " " + b.get(); });
        check("taking exactly everything is allowed", "true 0", () -> { AtomicLong b = new AtomicLong(50); return withdraw(b, 50) + " " + b.get(); });
        check("a withdrawal that does not fit returns false and changes nothing", "false 20",
            () -> { AtomicLong b = new AtomicLong(20); return withdraw(b, 21) + " " + b.get(); });
        check("two threads racing never overdraw", "1428 4", () -> {
            AtomicLong b = new AtomicLong(10_000);
            AtomicInteger ok = new AtomicInteger();
            Runnable work = () -> { for (int i = 0; i < 1_000; i++) if (withdraw(b, 7)) ok.incrementAndGet(); };
            Thread t1 = new Thread(work), t2 = new Thread(work);
            t1.start(); t2.start(); t1.join(); t2.join();
            return ok.get() + " " + b.get();
        });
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
