import java.util.*;

public class Practice {
    static class IdempotentLog {
        final List<String> records = new ArrayList<>();
        private final Map<Long, Integer> lastSeq = new HashMap<>();   // producer id -> last sequence number written

        String append(long producerId, int seq, String value) {
            int last = lastSeq.getOrDefault(producerId, -1);
            if (seq <= last) return "DUPLICATE";
            if (seq != last + 1) throw new IllegalStateException("producer " + producerId + " sent " + seq + ", expected " + (last + 1));
            lastSeq.put(producerId, seq);
            records.add(value);
            return "OK";
        }
    }

    // CHECKS
    static Object gap(IdempotentLog log, long producer, int seq) {
        try { log.append(producer, seq, "?"); return "accepted seq " + seq; }
        catch (IllegalStateException e) { return "rejected"; }
    }

    public static void main(String[] args) {
        check("messages in order are written", List.of("OK", "OK", List.of("a", "b")), () -> {
            IdempotentLog log = new IdempotentLog();
            return List.of(log.append(1, 0, "a"), log.append(1, 1, "b"), log.records);
        });
        check("a retry is acknowledged but not written again", List.of("DUPLICATE", "DUPLICATE", List.of("a", "b")), () -> {
            IdempotentLog log = new IdempotentLog();
            log.append(1, 0, "a"); log.append(1, 1, "b");
            return List.of(log.append(1, 1, "b"), log.append(1, 0, "a"), log.records);
        });
        check("the same value twice is two real messages", List.of("+1", "+1"), () -> {
            IdempotentLog log = new IdempotentLog();
            log.append(1, 0, "+1"); log.append(1, 1, "+1");
            return log.records;
        });
        check("each producer has its own sequence", List.of("a", "x", "y", "b"), () -> {
            IdempotentLog log = new IdempotentLog();
            log.append(1, 0, "a"); log.append(2, 0, "x"); log.append(2, 1, "y"); log.append(1, 1, "b");
            return log.records;
        });
        check("a gap in the sequence is an error", List.of("rejected", "rejected", List.of("a")), () -> {
            IdempotentLog log = new IdempotentLog();
            log.append(1, 0, "a");
            return List.of(gap(log, 1, 2), gap(log, 5, 1), log.records);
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
