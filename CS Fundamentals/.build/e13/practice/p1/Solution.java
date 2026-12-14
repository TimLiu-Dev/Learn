import java.util.Objects;
import java.util.TreeMap;

public class Practice {
    record Ack(int ackNo, int window) {}

    static class Receiver {
        private final int capacity;
        private int next = 0;                                       // next byte offset we expect
        private final StringBuilder unread = new StringBuilder();   // in-order bytes the app hasn't read yet
        private final TreeMap<Integer, String> held = new TreeMap<>(); // out-of-order segments, by offset

        Receiver(int capacity) { this.capacity = capacity; }

        Ack onSegment(int seq, String data) {
            if (seq > next) {
                held.put(seq, data);                                // a gap before it: keep it for later
            } else if (seq == next) {
                unread.append(data);
                next += data.length();
                String waiting;
                while ((waiting = held.remove(next)) != null) {     // the gap may be filled now
                    unread.append(waiting);
                    next += waiting.length();
                }
            }                                                       // seq < next: a duplicate we already have
            return ack();
        }

        String read(int max) {
            int n = Math.min(max, unread.length());
            String taken = unread.substring(0, n);
            unread.delete(0, n);
            return taken;
        }

        private Ack ack() { return new Ack(next, capacity - unread.length()); }
    }

    // CHECKS
    public static void main(String[] args) throws Exception {
        check("in-order segments", new Ack(5, 5), () -> { Receiver r = new Receiver(10); r.onSegment(0, "hel"); return r.onSegment(3, "lo"); });
        check("in-order data is readable", "hello", () -> { Receiver r = new Receiver(10); r.onSegment(0, "hel"); r.onSegment(3, "lo"); return r.read(10); });
        check("a gap repeats the ACK", new Ack(2, 8), () -> { Receiver r = new Receiver(10); r.onSegment(0, "ab"); return r.onSegment(4, "ef"); });
        check("filling the gap jumps the ACK", new Ack(6, 4), () -> { Receiver r = new Receiver(10); r.onSegment(0, "ab"); r.onSegment(4, "ef"); return r.onSegment(2, "cd"); });
        check("a duplicate is ignored", "ab", () -> { Receiver r = new Receiver(10); r.onSegment(0, "ab"); r.onSegment(0, "ab"); return r.read(10); });
        check("reading reopens a zero window", new Ack(4, 2), () -> { Receiver r = new Receiver(4); r.onSegment(0, "abcd"); r.read(2); return r.onSegment(4, ""); });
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
