import java.util.Set;
import java.util.TreeSet;

public class SameTag {
    public static void main(String[] args) {
        Set<String> onA = new TreeSet<>(), onB = new TreeSet<>(), tombstones = new TreeSet<>();
        onA.add("milk#1");            // A adds milk: A's first tag, numbered without the replica name
        onB.addAll(onA);              // B syncs
        tombstones.addAll(onA);       // A removes milk: it tombstones the tags it has seen
        onB.add("milk#1");            // B adds milk again: B's own first tag
        onA.addAll(onB);              // A syncs with B
        boolean present = onA.stream().anyMatch(t -> !tombstones.contains(t));
        System.out.println(present + " " + onA.size());
    }
}
