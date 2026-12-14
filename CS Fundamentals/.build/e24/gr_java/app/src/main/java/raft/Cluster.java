package raft;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.IntToLongFunction;

// Raft (§5 and §8 of the paper): election, log replication, commit, a KV state machine with client sessions,
// and crash-restart with persistent state, all inside World's unreliable network. No snapshots, no membership changes.

enum Role { FOLLOWER, CANDIDATE, LEADER }

/** Deliberate mistakes, switched on only by Part 3's mutation sweep. */
enum Bug { FORGET_VOTE, NO_UP_TO_DATE, OLD_TERM_COMMIT, TRUNCATE_ON_APPEND, NO_DEDUP }

record Entry(long term, Command cmd) {
    @Override public String toString() { return term + ":" + cmd; }
}

sealed interface Msg permits RequestVote, VoteReply, AppendEntries, AppendReply, ClientRequest, ClientReply { }
record RequestVote(long term, int from, int lastIndex, long lastTerm) implements Msg { }
record VoteReply(long term, int from, boolean granted) implements Msg { }
record AppendEntries(long term, int from, int prevIndex, long prevTerm, List<Entry> entries, int leaderCommit) implements Msg { }
record AppendReply(long term, int from, boolean success, int matchIndex,
                   long conflictTerm, int conflictIndex) implements Msg { }   // the §5.3 hint, used when success is false
record ClientRequest(Command cmd, int attempt) implements Msg { }
record ClientReply(int seq, int attempt, boolean ok, String result, Integer leaderHint) implements Msg { }

/** Persistent state (Figure 2): survives a crash. Every change is "on disk" before the next message is sent. */
class Disk {
    long term = 0;
    Integer votedFor = null;
    final List<Entry> log = new ArrayList<>();      // log.get(i - 1) holds index i
}

/** One server. Everything except disk is volatile and is lost in a crash. */
class Node {
    final int id;
    final Disk disk;
    Role role = Role.FOLLOWER;
    int commitIndex = 0;
    int lastApplied = 0;
    final Kv kv;
    final Set<Integer> votes = new LinkedHashSet<>();
    final int[] nextIndex;
    final int[] matchIndex;
    Integer leaderHint = null;
    int timerEpoch = 0;
    final Map<Integer, Integer> waiting = new LinkedHashMap<>();  // leader only: log index -> client address

    Node(int id, Disk disk, int n, boolean dedup) {
        this.id = id; this.disk = disk; this.kv = new Kv(dedup);
        nextIndex = new int[n]; matchIndex = new int[n];
    }

    long term() { return disk.term; }
    List<Entry> log() { return disk.log; }
    int lastIndex() { return disk.log.size(); }
    long lastTerm() { return disk.log.isEmpty() ? 0 : disk.log.get(disk.log.size() - 1).term(); }
    long termAt(int index) { return index == 0 ? 0 : disk.log.get(index - 1).term(); }

    /** The election restriction (§5.4.1): is a candidate's log at least as up-to-date as mine? */
    boolean isUpToDate(int lastIndex, long lastTerm) {
        return lastTerm > lastTerm() || (lastTerm == lastTerm() && lastIndex >= lastIndex());
    }
}

public class Cluster {
    /** The commit rule (Figure 2): the highest index stored on a majority, but only if it is from the current term. */
    static int majorityCommit(int[] matchIndex, IntToLongFunction termAt, long currentTerm, int commitIndex, boolean anyTerm) {
        int[] sorted = matchIndex.clone();
        Arrays.sort(sorted);                                       // ascending
        int n = sorted[sorted.length - 1 - sorted.length / 2];     // the top size/2 + 1 all hold index n or more
        return n > commitIndex && (anyTerm || termAt.applyAsLong(n) == currentTerm) ? n : commitIndex;
    }

    final int n;
    final Set<Bug> bugs;
    final World world;
    final List<Disk> disks = new ArrayList<>();
    final List<Node> nodes = new ArrayList<>();
    private final boolean[] up;
    final Invariants check = new Invariants();
    final List<Client> clients = new ArrayList<>();
    final List<String> history = new ArrayList<>();
    int elections = 0, stepDowns = 0, repairs = 0, redirects = 0, retries = 0;

    Cluster(long seed, int n, Faults faults, Set<Bug> bugs, int clientCount) {
        this.n = n; this.bugs = bugs;
        world = new World(seed, faults);
        up = new boolean[n];
        for (int i = 0; i < n; i++) {
            disks.add(new Disk());
            nodes.add(new Node(i, disks.get(i), n, !bugs.contains(Bug.NO_DEDUP)));
            up[i] = true;
        }
        for (int c = 0; c < clientCount; c++) clients.add(new Client(c));
    }

    Cluster(long seed, int n) { this(seed, n, Faults.reliable(), Set.of(), 0); }

    private void note(String text) { history.add(world.now() + " " + text); }
    boolean isUp(int id) { return up[id]; }
    private boolean alive(Node node) { return up[node.id] && nodes.get(node.id) == node; }

    private void send(int from, int to, Msg msg) {
        world.send(from, to, () -> {
            if (to >= n) clients.get(to - n).receive((ClientReply) msg);
            else if (up[to]) receive(nodes.get(to), msg);
        });
    }

    private void resetTimer(Node node) {
        int epoch = ++node.timerEpoch;
        world.schedule(150 + world.rnd.nextInt(151), () -> {
            if (alive(node) && node.timerEpoch == epoch && node.role != Role.LEADER) startElection(node);
        });
    }

    private void startElection(Node node) {
        node.role = Role.CANDIDATE;
        node.disk.term++;
        node.disk.votedFor = node.id;
        node.votes.clear(); node.votes.add(node.id);
        elections++;
        resetTimer(node);
        var rv = new RequestVote(node.term(), node.id, node.lastIndex(), node.lastTerm());
        for (int peer = 0; peer < n; peer++) if (peer != node.id) send(node.id, peer, rv);
    }

    private void receive(Node node, Msg msg) {
        if (msg instanceof ClientRequest req) { onClientRequest(node, req); return; }
        long term = switch (msg) {
            case RequestVote m -> m.term();
            case VoteReply m -> m.term();
            case AppendEntries m -> m.term();
            case AppendReply m -> m.term();
            default -> 0L;
        };
        if (term > node.term()) {                       // a newer term always wins (§5.1)
            if (node.role != Role.FOLLOWER) { stepDowns++; note("n" + (node.id + 1) + " steps down in term " + term); }
            node.disk.term = term; node.disk.votedFor = null;
            node.role = Role.FOLLOWER; node.waiting.clear();
        }
        switch (msg) {
            case RequestVote rv -> {
                boolean grant = rv.term() == node.term()
                    && (node.disk.votedFor == null || node.disk.votedFor == rv.from())
                    && (bugs.contains(Bug.NO_UP_TO_DATE) || node.isUpToDate(rv.lastIndex(), rv.lastTerm()));
                if (grant) { node.disk.votedFor = rv.from(); resetTimer(node); }
                send(node.id, rv.from(), new VoteReply(node.term(), node.id, grant));
            }
            case VoteReply vr -> {
                if (node.role == Role.CANDIDATE && vr.term() == node.term() && vr.granted()) {
                    node.votes.add(vr.from());
                    if (node.votes.size() > n / 2) becomeLeader(node);
                }
            }
            case AppendEntries ae -> onAppendEntries(node, ae);
            case AppendReply ar -> { if (node.role == Role.LEADER && ar.term() == node.term()) onAppendReply(node, ar); }
            default -> { }
        }
    }

    private void reply(Node node, AppendEntries msg, boolean ok, int match, long cTerm, int cIndex) {
        send(node.id, msg.from(), new AppendReply(node.term(), node.id, ok, match, cTerm, cIndex));
    }

    private void onAppendEntries(Node node, AppendEntries msg) {
        if (msg.term() < node.term()) { reply(node, msg, false, 0, 0, 0); return; }        // rule 1: a stale leader
        node.role = Role.FOLLOWER;
        node.leaderHint = msg.from();
        resetTimer(node);
        if (msg.prevIndex() > node.lastIndex()) { reply(node, msg, false, 0, 0, node.lastIndex() + 1); return; }  // rule 2: too short
        if (node.termAt(msg.prevIndex()) != msg.prevTerm()) {                            // rule 2: wrong term there
            long conflictTerm = node.termAt(msg.prevIndex());
            int first = msg.prevIndex();
            while (first > 1 && node.termAt(first - 1) == conflictTerm) first--;
            reply(node, msg, false, 0, conflictTerm, first);
            return;
        }
        List<Entry> log = node.log();
        if (bugs.contains(Bug.TRUNCATE_ON_APPEND)) {
            while (log.size() > msg.prevIndex()) log.remove(log.size() - 1);
        }
        int index = msg.prevIndex();
        for (Entry entry : msg.entries()) {
            index++;
            if (index <= node.lastIndex() && node.termAt(index) != entry.term()) {     // rule 3: conflict -> cut the tail
                while (log.size() >= index) log.remove(log.size() - 1);
                repairs++;
            }
            if (index > node.lastIndex()) log.add(entry);                               // rule 4: append what's new
        }
        int match = msg.prevIndex() + msg.entries().size();
        if (msg.leaderCommit() > node.commitIndex) {                                    // rule 5, never moving backwards
            node.commitIndex = Math.max(node.commitIndex, Math.min(msg.leaderCommit(), match));
            apply(node);
        }
        reply(node, msg, true, match, 0, 0);
    }

    private void onAppendReply(Node leader, AppendReply msg) {
        int f = msg.from();
        if (!msg.success()) {                         // jump back past the conflicting term (§5.3), then retry now
            leader.nextIndex[f] = Math.max(1, Math.min(msg.conflictIndex(), leader.lastIndex() + 1));
            sendAppend(leader, f);
            return;
        }
        leader.matchIndex[f] = Math.max(leader.matchIndex[f], msg.matchIndex());
        leader.nextIndex[f] = leader.matchIndex[f] + 1;
        int old = leader.commitIndex;
        int now = majorityCommit(leader.matchIndex, leader::termAt, leader.term(), old, bugs.contains(Bug.OLD_TERM_COMMIT));
        if (now > old) {
            leader.commitIndex = now;
            for (int i = old + 1; i <= now; i++) check.onCommit(i, leader.log().get(i - 1));
            apply(leader);
        }
    }

    private void apply(Node node) {
        while (node.lastApplied < node.commitIndex) {
            node.lastApplied++;
            Entry entry = node.log().get(node.lastApplied - 1);
            String result = node.kv.apply(entry.cmd());
            check.onApply(node.id, node.lastApplied, entry);
            Integer client = node.waiting.remove(node.lastApplied);
            if (client != null && node.role == Role.LEADER)
                send(node.id, client, new ClientReply(entry.cmd().seq(), -1, true, result, node.id));
        }
    }

    private void becomeLeader(Node node) {
        node.role = Role.LEADER;
        note("n" + (node.id + 1) + " is leader of term " + node.term());
        check.onLeader(node.term(), node.id, List.copyOf(node.log()));
        node.log().add(new Entry(node.term(), new Command(-1, 0, "noop")));   // §8: commit an entry from this term at once
        Arrays.fill(node.nextIndex, node.lastIndex());                          // just after the last entry before the no-op
        Arrays.fill(node.matchIndex, 0);
        node.matchIndex[node.id] = node.lastIndex();
        heartbeats(node, node.term());
    }

    private void sendAppend(Node leader, int peer) {
        int prev = leader.nextIndex[peer] - 1;
        List<Entry> entries = List.copyOf(leader.log().subList(prev, leader.log().size()));   // a copy: the log keeps growing
        send(leader.id, peer, new AppendEntries(leader.term(), leader.id, prev, leader.termAt(prev), entries, leader.commitIndex));
    }

    private void heartbeats(Node node, long term) {
        if (!alive(node) || node.role != Role.LEADER || node.term() != term) return;
        for (int peer = 0; peer < n; peer++) if (peer != node.id) sendAppend(node, peer);
        world.schedule(50, () -> heartbeats(node, term));
    }

    private void onClientRequest(Node node, ClientRequest req) {
        int client = n + req.cmd().client();
        if (node.role != Role.LEADER) {
            send(node.id, client, new ClientReply(req.cmd().seq(), req.attempt(), false, "", node.leaderHint));
            return;
        }
        node.log().add(new Entry(node.term(), req.cmd()));
        node.matchIndex[node.id] = node.lastIndex();
        node.waiting.put(node.lastIndex(), client);
        for (int peer = 0; peer < n; peer++) if (peer != node.id) sendAppend(node, peer);
    }

    /** For scripted tests: hand a command straight to node id. Only a leader accepts it. */
    boolean propose(int id, String op) {
        Node node = nodes.get(id);
        if (!up[id] || node.role != Role.LEADER) return false;
        node.log().add(new Entry(node.term(), new Command(-1, 0, op)));
        node.matchIndex[id] = node.lastIndex();
        return true;
    }

    void start() {
        for (Node node : nodes) resetTimer(node);
        for (Client c : clients) c.next();
    }

    void crash(int id) { up[id] = false; note("n" + (id + 1) + " crashes"); }

    void restart(int id) {
        if (bugs.contains(Bug.FORGET_VOTE)) disks.get(id).votedFor = null;    // the bug: votedFor was never written to disk
        nodes.set(id, new Node(id, disks.get(id), n, !bugs.contains(Bug.NO_DEDUP)));  // fresh volatile state, same disk
        up[id] = true;
        note("n" + (id + 1) + " restarts in term " + disks.get(id).term);
        resetTimer(nodes.get(id));
    }

    void partition(Set<Integer> side) { world.partition(side, n); note("partition " + side); }
    void heal() { world.heal(); note("heal"); }

    Node leader() {
        Node best = null;
        for (Node node : nodes)
            if (up[node.id] && node.role == Role.LEADER && (best == null || node.term() > best.term())) best = node;
        return best;
    }

    /** Run to timeMs, checking Log Matching every 50 ms of virtual time. */
    void runUntil(long timeMs) {
        while (world.now() < timeMs) {
            world.runUntil(Math.min(timeMs, world.now() + 50));
            check.checkLogMatching(nodes.stream().map(Node::log).toList());
        }
    }

    /** A client with one request in flight: on a timeout it tries a random server, on a redirect the hinted one. */
    class Client {
        final int id;
        int seq = 0;
        Command pending = null;
        boolean active = true;
        private int target = 0;
        private int attempt = 0;
        final List<String> results = new ArrayList<>();   // the result of each acknowledged command, in order

        Client(int id) { this.id = id; }

        void next() {
            if (!active) return;
            seq++;
            pending = new Command(id, seq, "add k" + id + " 1");
            target = world.rnd.nextInt(n);
            transmit();
        }

        private void transmit() {
            Command cmd = pending;
            if (cmd == null) return;
            int mine = ++attempt;
            send(n + id, target, new ClientRequest(cmd, mine));
            world.schedule(100, () -> {
                if (attempt == mine && pending == cmd) { retries++; target = world.rnd.nextInt(n); transmit(); }
            });
        }

        void receive(ClientReply r) {
            Command cmd = pending;
            if (cmd == null || r.seq() != cmd.seq()) return;
            if (r.ok()) {
                results.add(r.result());
                pending = null;
                world.schedule(5, this::next);
            } else if (r.attempt() == attempt) {        // ignore duplicated or late redirects
                redirects++;
                attempt++;
                target = Objects.requireNonNullElseGet(r.leaderHint(), () -> world.rnd.nextInt(n));
                world.schedule(5, this::transmit);
            }
        }
    }
}
