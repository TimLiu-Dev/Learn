import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

// Figure 8 of the Raft paper on a hand-driven cluster of five servers: no timers, no random delays.
// Every election and every AppendEntries happens because the script below says so, in the paper's order.
public class Figure8 {
    record Entry(int term, String cmd) { }

    static class Server {
        final String name;
        int term = 1;
        String votedFor = null;
        final List<Entry> log = new ArrayList<>(List.of(new Entry(1, "x=1")));   // index 1 is committed everywhere
        int commitIndex = 1;
        final List<String> applied = new ArrayList<>(List.of("x=1"));
        Server(String name) { this.name = name; }
        int termAt(int i) { return i == 0 ? 0 : log.get(i - 1).term(); }
        void apply() { while (applied.size() < commitIndex) applied.add(log.get(applied.size()).cmd()); }
        void adopt(int t) { if (t > term) { term = t; votedFor = null; } }
    }

    static class Cluster {
        private final boolean countOldTerms;
        final List<Server> s = new ArrayList<>();
        private Server leader = null;
        private final int[] matchIndex = new int[5];

        Cluster(boolean countOldTerms) {
            this.countOldTerms = countOldTerms;
            for (int i = 0; i < 5; i++) s.add(new Server("S" + (i + 1)));
        }

        /** The candidate starts a new term and asks the listed voters (the others are down or unreachable). */
        void elect(int c, List<Integer> voters) {
            Server cand = s.get(c);
            cand.term++; cand.votedFor = cand.name;
            List<String> yes = new ArrayList<>(List.of(cand.name));
            for (int vi : voters) {
                Server v = s.get(vi);
                v.adopt(cand.term);
                boolean upToDate = cand.termAt(cand.log.size()) > v.termAt(v.log.size())
                    || (cand.termAt(cand.log.size()) == v.termAt(v.log.size()) && cand.log.size() >= v.log.size());
                if (v.votedFor == null && upToDate) { v.votedFor = cand.name; yes.add(v.name); }
            }
            yes.sort(null);
            if (yes.size() >= 3) {
                leader = cand; Arrays.fill(matchIndex, 0); matchIndex[c] = cand.log.size();
                System.out.println("  " + cand.name + " wins term " + cand.term + " with votes from " + String.join(", ", yes));
            } else System.out.println("  " + cand.name + " loses term " + cand.term + ": only " + String.join(", ", yes) + " vote for it");
        }

        void append(String cmd) {
            leader.log.add(new Entry(leader.term, cmd));
            matchIndex[s.indexOf(leader)] = leader.log.size();
            System.out.println("  " + leader.name + " appends " + cmd + " at index " + leader.log.size() + " in term " + leader.term);
        }

        /** AppendEntries from the leader to server f until it holds the leader's log up to index upTo. */
        void replicate(int f, int upTo) {
            Server l = leader, fo = s.get(f);
            int next = upTo + 1;
            while (true) {
                int prev = next - 1;
                fo.adopt(l.term);
                if (prev <= fo.log.size() && fo.termAt(prev) == l.termAt(prev)) {
                    for (int i = prev + 1; i <= upTo; i++) {
                        if (i <= fo.log.size() && fo.termAt(i) != l.termAt(i)) {
                            System.out.println("  " + fo.name + " overwrites index " + i + ": " + fo.log.get(i - 1).cmd() + " (term " + fo.termAt(i) + ") is gone");
                            while (fo.log.size() >= i) fo.log.remove(fo.log.size() - 1);
                        }
                        if (i > fo.log.size()) fo.log.add(l.log.get(i - 1));
                    }
                    fo.commitIndex = Math.max(fo.commitIndex, Math.min(l.commitIndex, upTo)); fo.apply();
                    matchIndex[f] = Math.max(matchIndex[f], upTo);
                    break;
                }
                next--;                                      // refused: back up one entry and try again
            }
            int[] sorted = matchIndex.clone();
            Arrays.sort(sorted);
            int n = sorted[2];                               // stored on at least 3 of the 5 servers
            if (n > l.commitIndex && (countOldTerms || l.termAt(n) == l.term)) {
                l.commitIndex = n; l.apply();
                System.out.println("  " + l.name + " commits up to index " + n + " (" + l.log.get(n - 1).cmd() + ", term " + l.termAt(n) + ") and applies it");
            }
        }

        void show() {
            for (Server x : s)
                System.out.println(String.format("  %s log %-7s applied %s", x.name,
                    x.log.stream().map(e -> String.valueOf(e.term())).collect(Collectors.joining(" ")), String.join(", ", x.applied)));
            int most = s.stream().mapToInt(x -> x.applied.size()).max().orElse(0);
            for (int i = 1; i <= most; i++) {
                Set<String> at = new LinkedHashSet<>();
                for (Server x : s) if (x.applied.size() >= i) at.add(x.applied.get(i - 1));
                if (at.size() > 1) System.out.println("  STATE MACHINE SAFETY VIOLATED at index " + i + ": " + at);
            }
        }
    }

    static void story(String title, boolean countOldTerms, String ending) {
        System.out.println("== " + title);
        Cluster c = new Cluster(countOldTerms);
        System.out.println("(a) S1 leads term 2 and copies x=2 to S2 only");
        c.elect(0, List.of(1, 2, 3, 4)); c.append("x=2"); c.replicate(1, 2);
        System.out.println("(b) S1 crashes; S5 wins with S3 and S4 and takes x=3");
        c.elect(4, List.of(2, 3)); c.append("x=3");
        System.out.println("(c) S5 crashes; S1 restarts, wins with S2 and S3, sends index 2 to S2 and S3, takes x=4");
        c.elect(0, List.of(1, 2)); c.elect(0, List.of(1, 2)); c.replicate(1, 2); c.replicate(2, 2); c.append("x=4");
        if (ending.equals("d")) {
            System.out.println("(d) S1 crashes; S5 restarts and asks S2, S3, S4");
            c.elect(4, List.of(1, 2, 3)); c.elect(4, List.of(1, 2, 3));
            for (int f = 1; f <= 3; f++) c.replicate(f, 2);
            c.append("x=5"); for (int f = 1; f <= 3; f++) c.replicate(f, 3);
            for (int f = 1; f <= 3; f++) c.replicate(f, 3);   // a heartbeat round tells the followers the commit index
        } else {
            System.out.println("(e) S1 copies x=4 to S2 and S3 first, then crashes; S5 restarts and asks S2, S3, S4");
            c.replicate(1, 3); c.replicate(2, 3);
            c.elect(4, List.of(1, 2, 3)); c.elect(4, List.of(1, 2, 3));
        }
        c.show();
        System.out.println();
    }

    public static void main(String[] args) {
        story("Commit by counting copies of ANY term (unsafe)", true, "d");
        story("Commit by counting copies of the CURRENT term only (Raft)", false, "d");
        story("Raft, when S1 gets x=4 onto a majority before crashing", false, "e");
    }
}
