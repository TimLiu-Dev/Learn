// Two halves of exactly-once: a broker that drops retried duplicates (idempotent producer),
// and a consumer that stores its offset in the same place as its output.
import java.util.*;

public class Exactly {
    static class Broker {
        final List<String> log = new ArrayList<>();
        private final boolean idempotent;
        private final Map<Long, Integer> lastSeq = new HashMap<>();   // producer id -> last sequence number written
        Broker(boolean idempotent) { this.idempotent = idempotent; }

        String append(long producerId, int seq, String value) {
            if (idempotent) {
                int last = lastSeq.getOrDefault(producerId, -1);
                if (seq <= last) return "DUPLICATE";                  // already written: ack again, write nothing
                if (seq != last + 1) return "OUT_OF_ORDER (expected " + (last + 1) + ")";
                lastSeq.put(producerId, seq);
            }
            log.add(value);
            return "OK";
        }
    }

    // The producer resends until it gets an answer. The network loses the first answer for "b".
    static List<String> produce(Broker broker) {
        int lostAcks = 1;
        List<String> values = List.of("a", "b", "c");
        for (int seq = 0; seq < values.size(); seq++) {
            String v = values.get(seq);
            while (true) {
                String reply = broker.append(7, seq, v);
                if (v.equals("b") && lostAcks > 0) { lostAcks--; continue; }   // reply lost: retry
                if (!reply.equals("OK") && !reply.equals("DUPLICATE")) throw new IllegalStateException(reply);
                break;
            }
        }
        return broker.log;
    }

    static final List<String> CLICKS = List.of("/home", "/cart", "/home", "/pay", "/home", "/cart");

    // A "database" whose single write method is atomic, like one SQL transaction.
    static class Db { Map<String, Integer> counts = new LinkedHashMap<>(); int offset = 0; }

    static class Crash extends RuntimeException {}

    // Counts clicks per page. Every state change is a step; the run dies just before step crashAt.
    static void countClicks(Db db, int[] committed, boolean offsetInDb, int crashAt) {
        int[] steps = {0};
        Runnable step = () -> { if (steps[0]++ == crashAt) throw new Crash(); };
        int pos = offsetInDb ? db.offset : committed[0];                     // where a restarted consumer resumes
        while (pos < CLICKS.size()) {
            String page = CLICKS.get(pos);
            Map<String, Integer> newCounts = new LinkedHashMap<>(db.counts);
            newCounts.merge(page, 1, Integer::sum);
            step.run();
            if (offsetInDb) { db.counts = newCounts; db.offset = pos + 1; }   // one transaction
            else {
                db.counts = newCounts;
                step.run();
                committed[0] = pos + 1;                                       // separate offset commit
            }
            pos++;
        }
    }

    public static void main(String[] args) {
        System.out.println("idempotence off: log = " + produce(new Broker(false)));
        System.out.println("idempotence on:  log = " + produce(new Broker(true)));
        Broker b = new Broker(true);
        System.out.println("seq 0 -> " + b.append(9, 0, "x") + ", seq 2 -> " + b.append(9, 2, "z"));

        Map<String, Integer> truth = new LinkedHashMap<>();
        for (String c : CLICKS) truth.merge(c, 1, Integer::sum);
        System.out.println("truth: " + truth);
        for (boolean offsetInDb : new boolean[] { false, true }) {
            int wrong = 0, points = 0; String example = "";
            for (int crashAt = 0; crashAt <= 20; crashAt++) {
                Db db = new Db(); int[] committed = {0};
                try { countClicks(db, committed, offsetInDb, crashAt); } catch (Crash e) {
                    points++;
                    countClicks(db, committed, offsetInDb, -1);              // restart, no crash this time
                    if (!db.counts.equals(truth)) { wrong++; if (example.isEmpty()) example = " e.g. " + db.counts; }
                }
            }
            System.out.println((offsetInDb ? "offset in the same transaction: " : "offset committed separately:    ")
                    + points + " crash points, " + wrong + " wrong" + example);
        }
    }
}
