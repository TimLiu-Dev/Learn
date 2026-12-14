// An append-only, partitioned log in one JVM: topics, partitions chosen by key hash,
// offsets, retention, and a consumer group that commits its offsets.
import java.util.*;

public class Log {
    record Record(long offset, String key, String value) {}

    static class Partition {
        private final int retain;
        private final ArrayList<Record> records = new ArrayList<>();   // records[i] has offset startOffset + i
        private long startOffset = 0;                                  // oldest offset still kept
        Partition(int retain) { this.retain = retain; }
        long startOffset() { return startOffset; }
        long endOffset() { return startOffset + records.size(); }      // the offset the next append gets

        long append(String key, String value) {
            Record r = new Record(endOffset(), key, value);
            records.add(r);
            while (records.size() > retain) { records.remove(0); startOffset++; }   // retention
            return r.offset();
        }

        List<Record> read(long from, int max) {
            if (from < startOffset) throw new IndexOutOfBoundsException("offset " + from + " was deleted; log starts at " + startOffset);
            int i = (int) (from - startOffset);
            return List.copyOf(records.subList(i, Math.min(records.size(), i + max)));
        }
    }

    static class Topic {
        final String name;
        final List<Partition> partitions = new ArrayList<>();
        Topic(String name, int partitions, int retain) {
            this.name = name;
            for (int i = 0; i < partitions; i++) this.partitions.add(new Partition(retain));
        }
        int partitionFor(String key) { return Math.floorMod(key.hashCode(), partitions.size()); }
        long[] send(String key, String value) {
            int p = partitionFor(key);
            return new long[] { p, partitions.get(p).append(key, value) };
        }
    }

    static class Group {
        final Topic topic;
        final Map<Integer, Long> committed = new HashMap<>();   // partition -> next offset to read
        final TreeSet<String> members = new TreeSet<>();
        Group(Topic topic) { this.topic = topic; }

        // Round-robin: partition i goes to the (i mod n)-th member in sorted order.
        Map<String, List<Integer>> assignment() {
            List<String> ms = new ArrayList<>(members);
            Map<String, List<Integer>> out = new LinkedHashMap<>();
            for (String m : ms) out.put(m, new ArrayList<>());
            for (int p = 0; p < topic.partitions.size(); p++) out.get(ms.get(p % ms.size())).add(p);
            return out;
        }
    }

    // Reads one partition in batches of 3 and "crashes" while handling crashAt.
    static List<String> consume(Partition log, Group group, boolean commitFirst, String crashAt) {
        List<String> handled = new ArrayList<>();
        while (true) {
            long from = group.committed.getOrDefault(0, log.startOffset());
            List<Record> batch = log.read(from, 3);
            if (batch.isEmpty()) return handled;
            long next = batch.get(batch.size() - 1).offset() + 1;
            if (commitFirst) group.committed.put(0, next);                  // at-most-once
            for (Record r : batch) {
                if (r.value().equals(crashAt)) return handled;               // crash mid-batch
                handled.add(r.value());
            }
            if (!commitFirst) group.committed.put(0, next);                 // at-least-once
        }
    }

    public static void main(String[] args) {
        Topic clicks = new Topic("clicks", 3, 1_000);
        String[][] sends = { {"ana", "/home"}, {"ben", "/home"}, {"cy", "/cart"}, {"ana", "/cart"},
                             {"dee", "/home"}, {"ben", "/pay"}, {"ana", "/pay"} };
        for (String[] s : sends) {
            long[] po = clicks.send(s[0], s[1]);
            System.out.println("send " + s[0] + " " + s[1] + " -> partition " + po[0] + " offset " + po[1]);
        }
        for (int i = 0; i < clicks.partitions.size(); i++) {
            StringJoiner j = new StringJoiner(", ");
            for (Record r : clicks.partitions.get(i).read(0, 10)) j.add(r.offset() + ":" + r.key() + r.value());
            System.out.println("partition " + i + ": " + j);
        }

        Group g = new Group(clicks);
        g.members.addAll(List.of("c1", "c2")); System.out.println("members c1,c2    -> " + g.assignment());
        g.members.add("c3");                   System.out.println("c3 joins         -> " + g.assignment());
        g.members.remove("c1");                System.out.println("c1 leaves        -> " + g.assignment());

        Partition log = new Partition(100);
        for (int i = 0; i <= 5; i++) log.append("k", "e" + i);
        for (boolean commitFirst : new boolean[] { true, false }) {
            Group grp = new Group(new Topic("t", 1, 100));
            List<String> run1 = consume(log, grp, commitFirst, "e4");
            List<String> run2 = consume(log, grp, commitFirst, null);     // the restarted consumer
            System.out.println((commitFirst ? "commit, then process: " : "process, then commit: ")
                    + "before crash " + run1 + ", after restart " + run2);
        }

        Partition shortLog = new Partition(4);
        for (int i = 0; i <= 5; i++) shortLog.append("k", "r" + i);
        long stale = 1;
        try { shortLog.read(stale, 10); } catch (IndexOutOfBoundsException e) {
            List<String> vals = new ArrayList<>();
            for (Record r : shortLog.read(shortLog.startOffset(), 10)) vals.add(r.value());
            System.out.println("retention: " + e.getMessage() + "; reset to earliest -> " + vals);
        }
    }
}
