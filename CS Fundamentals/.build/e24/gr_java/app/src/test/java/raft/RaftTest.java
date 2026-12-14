package raft;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.IntToLongFunction;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class RaftTest {
    private static List<Cluster> runs;                  // shared: 200 seeded chaos runs, computed once

    private static synchronized List<Cluster> runs() {
        if (runs == null) {
            runs = new ArrayList<>();
            for (long seed = 1; seed <= 200; seed++) runs.add(App.chaos(seed));
        }
        return runs;
    }

    private void noViolation(String property) {
        for (int i = 0; i < runs().size(); i++) {
            List<String> v = runs().get(i).check.violations.stream().filter(s -> s.startsWith(property)).toList();
            assertTrue(v.isEmpty(), "seed " + (i + 1) + ": " + v);
        }
    }

    @Test @DisplayName("election safety - at most one leader per term, over 200 chaos seeds")
    void electionSafety() { noViolation("Election Safety"); }

    @Test @DisplayName("log matching - same index and term means identical prefixes, checked every 50 ms")
    void logMatching() { noViolation("Log Matching"); }

    @Test @DisplayName("leader completeness - every new leader holds every committed entry")
    void leaderCompleteness() { noViolation("Leader Completeness"); }

    @Test @DisplayName("state machine safety - no two nodes apply different entries at one index")
    void stateMachineSafety() { noViolation("State Machine Safety"); }

    @Test @DisplayName("after the chaos stops, every node converges on one log, one commit index and one KV state")
    void converges() {
        for (int i = 0; i < runs().size(); i++) assertEquals(List.of(), App.converged(runs().get(i)), "seed " + (i + 1));
    }

    @Test @DisplayName("exactly once - each client's k-th acknowledged increment returned k, despite retries and duplicates")
    void exactlyOnce() {
        for (int i = 0; i < runs().size(); i++) {
            Cluster c = runs().get(i);
            assertEquals(List.of(), App.exactlyOnce(c), "seed " + (i + 1));
            assertTrue(c.clients.stream().mapToInt(cl -> cl.results.size()).sum() > 0, "seed " + (i + 1) + ": no progress at all");
        }
    }

    @Test @DisplayName("figure 8 - an old-term entry on a majority is not committed until a current-term entry is")
    void figure8() {
        long[] terms = {1, 2, 4};                           // S1's log in Figure 8(c): index 1, 2, 3
        IntToLongFunction termAt = i -> terms[i - 1];
        assertEquals(1, Cluster.majorityCommit(new int[] {3, 2, 2, 1, 1}, termAt, 4, 1, false));
        assertEquals(2, Cluster.majorityCommit(new int[] {3, 2, 2, 1, 1}, termAt, 4, 1, true), "the unsafe rule");
        assertEquals(3, Cluster.majorityCommit(new int[] {3, 3, 3, 1, 1}, termAt, 4, 1, false), "Figure 8(e)");
    }

    @Test @DisplayName("seven nodes holding figure 7's logs converge on one log")
    void figure7() {
        int[][] figure7 = {
            {1, 1, 1, 4, 4, 5, 5, 6, 6, 6},                 // the leader for term 8
            {1, 1, 1, 4, 4, 5, 5, 6, 6},                    // (a)
            {1, 1, 1, 4},                                   // (b)
            {1, 1, 1, 4, 4, 5, 5, 6, 6, 6, 6},              // (c)
            {1, 1, 1, 4, 4, 5, 5, 6, 6, 6, 7, 7},           // (d)
            {1, 1, 1, 4, 4, 4, 4},                          // (e)
            {1, 1, 1, 2, 2, 2, 3, 3, 3, 3, 3},              // (f)
        };
        Cluster c = new Cluster(5, 7);
        for (int id = 0; id < figure7.length; id++) {
            int[] terms = figure7[id];
            for (int i = 0; i < terms.length; i++)
                c.disks.get(id).log.add(new Entry(terms[i], new Command(-1, 0, "put i" + (i + 1) + " " + terms[i])));
            c.disks.get(id).term = id == 0 ? 8 : terms[terms.length - 1];
        }
        c.start();
        c.runUntil(3_000);
        Node leader = c.leader();
        assertNotNull(leader);
        assertTrue(c.nodes.stream().allMatch(nd -> nd.log().equals(leader.log()) && nd.commitIndex == leader.log().size()),
            c.nodes.stream().map(nd -> nd.log().size()).toList().toString());
        assertEquals(List.of(), c.check.violations);
    }

    @Test @DisplayName("a leader cut off in a minority cannot commit, and its entry is dropped after the heal")
    void minority() {
        Cluster c = new Cluster(7, 5);
        c.start();
        c.runUntil(1_000);
        Node old = c.leader();
        assertNotNull(old);
        int other = old.id == 0 ? 1 : 0;
        c.partition(Set.of(old.id, other));
        int before = old.commitIndex;
        assertTrue(c.propose(old.id, "put x 3"));            // accepted...
        c.runUntil(2_000);
        assertEquals(before, old.commitIndex);               // ...but never committed
        Node fresh = c.leader();
        assertNotNull(fresh);
        assertTrue(fresh.term() > old.term());
        c.heal();
        c.runUntil(3_000);
        assertTrue(c.nodes.stream().noneMatch(nd -> nd.log().stream().anyMatch(e -> e.cmd().op().equals("put x 3"))));
    }

    @Test @DisplayName("a restarted node keeps term, vote and log, and rebuilds its KV by replaying the log")
    void restart() {
        Cluster c = new Cluster(2, 5);
        c.start();
        c.runUntil(1_000);
        Node leader = c.leader();
        assertNotNull(leader);
        for (int v = 1; v <= 3; v++) c.propose(leader.id, "put x" + v + " " + v);
        c.runUntil(1_500);
        int f = leader.id == 0 ? 1 : 0;
        long term = c.disks.get(f).term;
        Integer vote = c.disks.get(f).votedFor;
        List<Entry> log = List.copyOf(c.disks.get(f).log);
        c.crash(f);
        c.restart(f);
        assertEquals(term, c.nodes.get(f).term());
        assertEquals(vote, c.disks.get(f).votedFor);
        assertEquals(log, c.nodes.get(f).log());
        assertEquals(0, c.nodes.get(f).commitIndex);         // volatile: learned again from the leader
        assertTrue(c.nodes.get(f).kv.data.isEmpty());
        c.runUntil(2_500);
        assertEquals(Map.of("x1", 1L, "x2", 2L, "x3", 3L), c.nodes.get(f).kv.data);
    }

    @Test @DisplayName("one seed always replays the same history")
    void deterministic() {
        Cluster a = App.chaos(3), b = App.chaos(3);
        assertEquals(a.history, b.history);
        assertEquals(a.world.sent, b.world.sent);
        assertNotEquals(a.history, App.chaos(4).history);
    }
}
