import java.util.*;
import java.util.stream.*;

// Appending one block to a file means three writes: the data block Db, the inode I and the bitmap B.
// Crash at every possible moment, recover, and check what the disk says.
public class Crash {
    record Disk(boolean db, boolean inode, boolean bitmap, Set<String> journal) {
        static final Disk EMPTY = new Disk(false, false, false, Set.of());
        Disk withJournal(Set<String> j) { return new Disk(db, inode, bitmap, j); }
    }

    static Disk write(Disk d, String w) {
        return switch (w) {
            case "Db" -> new Disk(true, d.inode(), d.bitmap(), d.journal());
            case "I" -> new Disk(d.db(), true, d.bitmap(), d.journal());
            case "B" -> new Disk(d.db(), d.inode(), true, d.journal());
            default -> {                                         // "J:..." blocks go to the journal
                Set<String> j = new LinkedHashSet<>(d.journal()); j.add(w);
                yield d.withJournal(Set.copyOf(j));
            }
        };
    }

    static Disk recover(Disk d) {                                // replay only a committed transaction
        Set<String> j = d.journal();
        if (!j.contains("J:TxE")) return d.withJournal(Set.of());
        return new Disk(d.db() || j.contains("J:Db"), d.inode() || j.contains("J:I"),
                        d.bitmap() || j.contains("J:B"), Set.of());
    }

    static String verdict(Disk d) {
        if (d.inode() && d.bitmap() && d.db()) return "ok: new data";
        if (!d.inode() && !d.bitmap()) return "ok: as if the write never happened";
        if (d.inode() && !d.bitmap())
            return "INCONSISTENT: inode points to a block the bitmap calls free" + (d.db() ? "" : ", and it holds garbage");
        if (!d.inode() && d.bitmap()) return "INCONSISTENT: space leak, block allocated but unused";
        return "consistent metadata, but the file now reads GARBAGE";
    }

    // Every disk state a crash can leave: all earlier steps finished, any subset of the current step's writes.
    static Set<Disk> crashStates(List<List<String>> steps) {
        Set<Disk> states = new LinkedHashSet<>();
        Disk done = Disk.EMPTY;
        for (List<String> step : steps) {
            for (int mask = 0; mask < (1 << step.size()); mask++) {
                Disk d = done;
                for (int i = 0; i < step.size(); i++) if ((mask >> i & 1) == 1) d = write(d, step.get(i));
                states.add(d);
            }
            for (String w : step) done = write(done, w);          // "wait for these writes to complete"
        }
        states.add(done);
        return states;
    }

    static void print(Set<Disk> states) {
        Map<String, Long> outcomes = states.stream().map(d -> verdict(recover(d)))
            .collect(Collectors.groupingBy(v -> v, LinkedHashMap::new, Collectors.counting()));
        outcomes.forEach((v, n) -> System.out.println("  " + n + " x " + v));
    }

    public static void main(String[] args) {
        System.out.println("no journal, all three writes in flight at once:");
        print(crashStates(List.of(List.of("Db", "I", "B"))));

        Map<String, List<List<String>>> modes = new LinkedHashMap<>();
        modes.put("data journaling", List.of(List.of("J:TxB", "J:I", "J:B", "J:Db"), List.of("J:TxE"), List.of("I", "B", "Db")));
        modes.put("ordered (metadata) journaling", List.of(List.of("Db", "J:TxB", "J:I", "J:B"), List.of("J:TxE"), List.of("I", "B")));
        modes.put("BUG: data written with the commit", List.of(List.of("J:TxB", "J:I", "J:B"), List.of("Db", "J:TxE"), List.of("I", "B")));
        modes.forEach((name, steps) -> {
            System.out.println(name + ", " + steps.stream().mapToInt(List::size).sum() + " block writes:");
            print(crashStates(steps));
        });
    }
}
