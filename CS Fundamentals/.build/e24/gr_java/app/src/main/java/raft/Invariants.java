package raft;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;

/** Figure 3's safety properties, checked while the simulation runs. Each check records the first few violations. */
public class Invariants {
    private final Map<Long, Set<Integer>> leaders = new TreeMap<>();   // term -> who became leader in it
    private final Map<Integer, Entry> committed = new TreeMap<>();     // index -> the entry a leader committed there
    private final Map<Integer, Entry> applied = new TreeMap<>();       // index -> the first entry any node applied there
    final List<String> violations = new ArrayList<>();

    private void fail(String text) { if (violations.size() < 5) violations.add(text); }

    /** Election Safety, and Leader Completeness: a new leader must hold every entry committed so far. */
    void onLeader(long term, int id, List<Entry> log) {
        Set<Integer> ids = leaders.computeIfAbsent(term, t -> new TreeSet<>());
        ids.add(id);
        if (ids.size() > 1) fail("Election Safety: term " + term + " has leaders " + ids.stream().map(i -> "n" + (i + 1)).toList());
        for (var e : committed.entrySet()) {
            int index = e.getKey();
            if (index > log.size() || !log.get(index - 1).equals(e.getValue()))
                fail("Leader Completeness: n" + (id + 1) + ", leader of term " + term + ", lacks committed index " + index + " (" + e.getValue() + ")");
        }
    }

    void onCommit(int index, Entry entry) {
        Entry first = committed.putIfAbsent(index, entry);
        if (first != null && !first.equals(entry)) fail("Committed twice: index " + index + " was " + first + ", now " + entry);
    }

    /** State Machine Safety: nobody applies a different entry at an index someone already applied. */
    void onApply(int id, int index, Entry entry) {
        Entry first = applied.putIfAbsent(index, entry);
        if (first != null && !first.equals(entry))
            fail("State Machine Safety: n" + (id + 1) + " applied " + entry + " at index " + index + ", another node applied " + first);
    }

    /** Log Matching: if two logs hold an entry with the same index and term, they are identical up to there. */
    void checkLogMatching(List<List<Entry>> logs) {
        for (int a = 0; a < logs.size(); a++)
            for (int b = a + 1; b < logs.size(); b++) {
                List<Entry> x = logs.get(a), y = logs.get(b);
                int i = Math.min(x.size(), y.size());
                while (i > 0 && x.get(i - 1).term() != y.get(i - 1).term()) i--;
                if (!x.subList(0, i).equals(y.subList(0, i)))
                    fail("Log Matching: n" + (a + 1) + " and n" + (b + 1) + " agree on the term at index " + i + " but differ before it");
            }
    }
}
