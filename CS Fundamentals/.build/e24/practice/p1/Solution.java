import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class Practice {
    record Entry(int term, String cmd) { }
    // What the leader sends. Index i lives at log.get(i - 1); prevIndex = 0 means "before the first entry".
    record Append(int term, int prevIndex, int prevTerm, List<Entry> entries, int leaderCommit) { }
    record Reply(int term, boolean success, int matchIndex) { }

    static class Follower {
        int term;
        final List<Entry> log;
        int commitIndex = 0;
        Follower(int term, List<Entry> log) { this.term = term; this.log = new ArrayList<>(log); }
        int termAt(int index) { return index == 0 ? 0 : log.get(index - 1).term(); }

        Reply receive(Append req) {
            if (req.term() < term) return new Reply(term, false, 0);             // rule 1: a stale leader
            term = req.term();                                                  // a newer term is adopted
            if (req.prevIndex() > log.size() || termAt(req.prevIndex()) != req.prevTerm()) return new Reply(term, false, 0);
            int index = req.prevIndex();
            for (Entry entry : req.entries()) {
                index++;
                if (index <= log.size() && termAt(index) != entry.term())       // rule 3: a conflict
                    while (log.size() >= index) log.remove(log.size() - 1);
                if (index > log.size()) log.add(entry);                         // rule 4
            }
            int last = req.prevIndex() + req.entries().size();
            if (req.leaderCommit() > commitIndex) commitIndex = Math.max(commitIndex, Math.min(req.leaderCommit(), last));
            return new Reply(term, true, last);
        }
    }

    // CHECKS
    static Entry e(int term, String cmd) { return new Entry(term, cmd); }

    public static void main(String[] args) {
        check("an empty follower takes the first entries", List.of(new Reply(1, true, 2), List.of(e(1, "a"), e(1, "b"))), () -> {
            Follower f = new Follower(1, List.of());
            return List.of(f.receive(new Append(1, 0, 0, List.of(e(1, "a"), e(1, "b")), 0)), f.log);
        });
        check("a missing or mismatched prevIndex is refused", List.of(new Reply(2, false, 0), new Reply(2, false, 0), List.of(e(1, "a"), e(1, "b"))), () -> {
            Follower f = new Follower(2, List.of(e(1, "a"), e(1, "b")));
            return List.of(f.receive(new Append(2, 3, 2, List.of(e(2, "d")), 0)), f.receive(new Append(2, 2, 2, List.of(e(2, "d")), 0)), f.log);
        });
        check("a stale term is refused and a newer one is adopted", List.of(new Reply(5, false, 0), new Reply(7, true, 1), 7), () -> {
            Follower f = new Follower(5, List.of(e(1, "a")));
            Reply r1 = f.receive(new Append(4, 1, 1, List.of(e(4, "x")), 1));
            Reply r2 = f.receive(new Append(7, 1, 1, List.of(), 0));
            return List.of(r1, r2, f.term);
        });
        check("a conflicting entry is deleted with everything after it", List.of(new Reply(3, true, 2), List.of(e(1, "a"), e(3, "B"))), () -> {
            Follower f = new Follower(3, List.of(e(1, "a"), e(2, "b"), e(2, "c"), e(2, "d")));
            return List.of(f.receive(new Append(3, 1, 1, List.of(e(3, "B")), 0)), f.log);
        });
        check("a late, shorter AppendEntries does not erase entries", List.of(new Reply(1, true, 1), List.of(e(1, "a"), e(1, "b"), e(1, "c"))), () -> {
            Follower f = new Follower(1, List.of());
            f.receive(new Append(1, 0, 0, List.of(e(1, "a"), e(1, "b"), e(1, "c")), 0));
            return List.of(f.receive(new Append(1, 0, 0, List.of(e(1, "a")), 0)), f.log);
        });
        check("commitIndex is min(leaderCommit, last new index) and never goes back", List.of(3, 3), () -> {
            Follower f = new Follower(1, List.of());
            f.receive(new Append(1, 0, 0, List.of(e(1, "a"), e(1, "b"), e(1, "c")), 5));
            int first = f.commitIndex;
            f.receive(new Append(1, 1, 1, List.of(), 9));
            return List.of(first, f.commitIndex);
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
