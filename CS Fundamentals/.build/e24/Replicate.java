import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

// Figure 7 of the Raft paper, replayed in lock-step: the new leader of term 8 brings each follower's log
// in line with its own, using only AppendEntries. A log is just its entries' terms: log.get(i - 1) is index i.
public class Replicate {
    record Append(int prevIndex, int prevTerm, List<Integer> entries) { }
    record Reply(boolean success, int matchIndex, int conflictTerm, int conflictIndex) { }

    static int termAt(List<Integer> log, int index) { return index == 0 ? 0 : log.get(index - 1); }

    /** The follower: Figure 2's AppendEntries receiver, rules 2-4. On a refusal it adds the §5.3 hint. */
    static Reply receive(List<Integer> log, Append req) {
        if (req.prevIndex() > log.size()) return new Reply(false, 0, 0, log.size() + 1);   // too short
        if (termAt(log, req.prevIndex()) != req.prevTerm()) {
            int conflictTerm = termAt(log, req.prevIndex());
            int first = req.prevIndex();
            while (first > 1 && termAt(log, first - 1) == conflictTerm) first--;       // first index I hold for that term
            return new Reply(false, 0, conflictTerm, first);
        }
        int index = req.prevIndex();
        for (int term : req.entries()) {
            index++;
            if (index <= log.size() && log.get(index - 1) != term)                     // conflict: delete it and all after
                while (log.size() >= index) log.remove(log.size() - 1);
            if (index > log.size()) log.add(term);
        }
        return new Reply(true, req.prevIndex() + req.entries().size(), 0, 0);
    }

    /** The leader, for one follower: returns how many AppendEntries it took until one succeeded. */
    static int sync(List<Integer> leader, List<Integer> follower, boolean hint, boolean trace) {
        int nextIndex = 11;                 // "the index just after the last one in its log (11 in Figure 7)"
        int rpcs = 0;
        while (true) {
            int prev = nextIndex - 1;
            Reply reply = receive(follower, new Append(prev, termAt(leader, prev), List.copyOf(leader.subList(prev, leader.size()))));
            rpcs++;
            if (trace) System.out.println(String.format("  prevIndex=%-2d prevTerm=%d  %s", prev, termAt(leader, prev),
                reply.success() ? "accepted, matchIndex=" + reply.matchIndex()
                    : "refused (conflictTerm=" + reply.conflictTerm() + ", conflictIndex=" + reply.conflictIndex() + ")"));
            if (reply.success()) return rpcs;
            nextIndex = hint ? reply.conflictIndex() : nextIndex - 1;
        }
    }

    static String show(List<Integer> log) { return log.stream().map(String::valueOf).collect(Collectors.joining(" ")); }

    public static void main(String[] args) {
        List<Integer> leader = List.of(1, 1, 1, 4, 4, 5, 5, 6, 6, 6, 8);    // a client command arrived: index 11, term 8
        Map<String, List<Integer>> followers = new LinkedHashMap<>();
        followers.put("a", List.of(1, 1, 1, 4, 4, 5, 5, 6, 6));
        followers.put("b", List.of(1, 1, 1, 4));
        followers.put("c", List.of(1, 1, 1, 4, 4, 5, 5, 6, 6, 6, 6));
        followers.put("d", List.of(1, 1, 1, 4, 4, 5, 5, 6, 6, 6, 7, 7));
        followers.put("e", List.of(1, 1, 1, 4, 4, 4, 4));
        followers.put("f", List.of(1, 1, 1, 2, 2, 2, 3, 3, 3, 3, 3));
        System.out.println("leader    " + show(leader));
        System.out.println("(f) backing up one entry per refusal:");
        sync(leader, new ArrayList<>(followers.get("f")), false, true);
        System.out.println("(f) with the conflict hint:");
        sync(leader, new ArrayList<>(followers.get("f")), true, true);
        System.out.println();
        System.out.println(String.format("%-9s %-26s %-6s %-5s %s", "follower", "before", "naive", "hint", "after"));
        int naive = 0, hinted = 0;
        for (var f : followers.entrySet()) {
            List<Integer> a = new ArrayList<>(f.getValue()), b = new ArrayList<>(f.getValue());
            int n = sync(leader, a, false, false);
            int h = sync(leader, b, true, false);
            if (!a.equals(leader) || !b.equals(leader)) throw new IllegalStateException("not repaired");
            naive += n; hinted += h;
            System.out.println(String.format("%-9s %-26s %-6d %-5d %s", "(" + f.getKey() + ")", show(f.getValue()), n, h, show(a)));
        }
        System.out.println(String.format("%-9s %-26s %-6d %-5d", "total", "", naive, hinted));
    }
}
