package raft

// Raft (§5 and §8 of the paper): election, log replication, commit, a KV state machine with client sessions,
// and crash-restart with persistent state, all inside World's unreliable network. No snapshots, no membership changes.

enum class Role { FOLLOWER, CANDIDATE, LEADER }

/** Deliberate mistakes, switched on only by Part 3's mutation sweep. */
enum class Bug { FORGET_VOTE, NO_UP_TO_DATE, OLD_TERM_COMMIT, TRUNCATE_ON_APPEND, NO_DEDUP }

data class Entry(val term: Long, val cmd: Command) {
    override fun toString() = "$term:$cmd"
}

sealed interface Msg
data class RequestVote(val term: Long, val from: Int, val lastIndex: Int, val lastTerm: Long) : Msg
data class VoteReply(val term: Long, val from: Int, val granted: Boolean) : Msg
data class AppendEntries(
    val term: Long, val from: Int, val prevIndex: Int, val prevTerm: Long,
    val entries: List<Entry>, val leaderCommit: Int,
) : Msg
data class AppendReply(
    val term: Long, val from: Int, val success: Boolean, val matchIndex: Int,
    val conflictTerm: Long, val conflictIndex: Int,          // the §5.3 hint, used when success is false
) : Msg
data class ClientRequest(val cmd: Command, val attempt: Int) : Msg
data class ClientReply(val seq: Int, val attempt: Int, val ok: Boolean, val result: String, val leaderHint: Int?) : Msg

/** Persistent state (Figure 2): survives a crash. Every change is "on disk" before the next message is sent. */
class Disk {
    var term = 0L
    var votedFor: Int? = null
    val log = mutableListOf<Entry>()        // log[i - 1] holds index i
}

/** One server. Everything except [disk] is volatile and is lost in a crash. */
class Node(val id: Int, val disk: Disk, n: Int, dedup: Boolean) {
    var role = Role.FOLLOWER
    var commitIndex = 0
    var lastApplied = 0
    val kv = Kv(dedup)
    val votes = mutableSetOf<Int>()
    val nextIndex = IntArray(n)
    val matchIndex = IntArray(n)
    var leaderHint: Int? = null
    var timerEpoch = 0
    val waiting = mutableMapOf<Int, Int>()  // leader only: log index -> client address waiting for its result

    val term get() = disk.term
    val log get() = disk.log
    fun lastIndex() = log.size
    fun lastTerm() = log.lastOrNull()?.term ?: 0L
    fun termAt(index: Int) = if (index == 0) 0L else log[index - 1].term

    /** The election restriction (§5.4.1): is a candidate's log at least as up-to-date as mine? */
    fun isUpToDate(lastIndex: Int, lastTerm: Long) =
        lastTerm > lastTerm() || (lastTerm == lastTerm() && lastIndex >= lastIndex())
}

/** The commit rule (Figure 2): the highest index stored on a majority, but only if it is from the current term. */
fun majorityCommit(matchIndex: IntArray, termAt: (Int) -> Long, currentTerm: Long, commitIndex: Int, anyTerm: Boolean = false): Int {
    val sorted = matchIndex.sortedDescending()
    val n = sorted[matchIndex.size / 2]     // sorted[0..size/2] is a majority, all holding index n or more
    return if (n > commitIndex && (anyTerm || termAt(n) == currentTerm)) n else commitIndex
}

class Cluster(seed: Long, val n: Int = 5, faults: Faults = Faults(), val bugs: Set<Bug> = emptySet(), clientCount: Int = 0) {
    val world = World(seed, faults)
    val disks = List(n) { Disk() }
    val nodes = MutableList(n) { Node(it, disks[it], n, Bug.NO_DEDUP !in bugs) }
    private val up = BooleanArray(n) { true }
    val check = Invariants()
    val clients = List(clientCount) { Client(it) }
    val history = mutableListOf<String>()
    var elections = 0; var stepDowns = 0; var repairs = 0; var redirects = 0; var retries = 0

    private fun note(text: String) { history += "${world.now} $text" }
    fun isUp(id: Int) = up[id]
    private fun alive(node: Node) = up[node.id] && nodes[node.id] === node

    private fun send(from: Int, to: Int, msg: Msg) = world.send(from, to) {
        if (to >= n) clients[to - n].receive(msg as ClientReply)
        else if (up[to]) receive(nodes[to], msg)
    }

    private fun resetTimer(node: Node) {
        val epoch = ++node.timerEpoch
        world.schedule(150L + world.rnd.nextInt(151)) {
            if (alive(node) && node.timerEpoch == epoch && node.role != Role.LEADER) startElection(node)
        }
    }

    private fun startElection(node: Node) {
        node.role = Role.CANDIDATE
        node.disk.term++
        node.disk.votedFor = node.id
        node.votes.clear(); node.votes += node.id
        elections++
        resetTimer(node)
        val rv = RequestVote(node.term, node.id, node.lastIndex(), node.lastTerm())
        for (peer in 0 until n) if (peer != node.id) send(node.id, peer, rv)
    }

    private fun receive(node: Node, msg: Msg) {
        if (msg is ClientRequest) return onClientRequest(node, msg)
        val term = when (msg) {
            is RequestVote -> msg.term; is VoteReply -> msg.term
            is AppendEntries -> msg.term; is AppendReply -> msg.term; else -> 0L
        }
        if (term > node.term) {                       // a newer term always wins (§5.1)
            if (node.role != Role.FOLLOWER) { stepDowns++; note("n${node.id + 1} steps down in term $term") }
            node.disk.term = term; node.disk.votedFor = null
            node.role = Role.FOLLOWER; node.waiting.clear()
        }
        when (msg) {
            is RequestVote -> {
                val grant = msg.term == node.term &&
                    (node.disk.votedFor == null || node.disk.votedFor == msg.from) &&
                    (Bug.NO_UP_TO_DATE in bugs || node.isUpToDate(msg.lastIndex, msg.lastTerm))
                if (grant) { node.disk.votedFor = msg.from; resetTimer(node) }
                send(node.id, msg.from, VoteReply(node.term, node.id, grant))
            }
            is VoteReply -> if (node.role == Role.CANDIDATE && msg.term == node.term && msg.granted) {
                node.votes += msg.from
                if (node.votes.size > n / 2) becomeLeader(node)
            }
            is AppendEntries -> onAppendEntries(node, msg)
            is AppendReply -> if (node.role == Role.LEADER && msg.term == node.term) onAppendReply(node, msg)
            else -> {}
        }
    }

    private fun onAppendEntries(node: Node, msg: AppendEntries) {
        fun reply(ok: Boolean, match: Int, cTerm: Long, cIndex: Int) =
            send(node.id, msg.from, AppendReply(node.term, node.id, ok, match, cTerm, cIndex))
        if (msg.term < node.term) return reply(false, 0, 0, 0)                     // rule 1: a stale leader
        node.role = Role.FOLLOWER
        node.leaderHint = msg.from
        resetTimer(node)
        if (msg.prevIndex > node.lastIndex()) return reply(false, 0, 0, node.lastIndex() + 1)   // rule 2: too short
        if (node.termAt(msg.prevIndex) != msg.prevTerm) {                         // rule 2: wrong term there
            val conflictTerm = node.termAt(msg.prevIndex)
            var first = msg.prevIndex
            while (first > 1 && node.termAt(first - 1) == conflictTerm) first--
            return reply(false, 0, conflictTerm, first)
        }
        if (Bug.TRUNCATE_ON_APPEND in bugs) {
            while (node.log.size > msg.prevIndex) node.log.removeAt(node.log.size - 1)
        }
        var index = msg.prevIndex
        for (entry in msg.entries) {
            index++
            if (index <= node.lastIndex() && node.termAt(index) != entry.term) {   // rule 3: conflict -> cut the tail
                while (node.log.size >= index) node.log.removeAt(node.log.size - 1)
                repairs++
            }
            if (index > node.lastIndex()) node.log += entry                        // rule 4: append what's new
        }
        val match = msg.prevIndex + msg.entries.size
        if (msg.leaderCommit > node.commitIndex) {                                 // rule 5, never moving backwards
            node.commitIndex = maxOf(node.commitIndex, minOf(msg.leaderCommit, match))
            apply(node)
        }
        reply(true, match, 0, 0)
    }

    private fun onAppendReply(leader: Node, msg: AppendReply) {
        val f = msg.from
        if (!msg.success) {                         // jump back past the conflicting term (§5.3), then retry now
            leader.nextIndex[f] = maxOf(1, minOf(msg.conflictIndex, leader.lastIndex() + 1))
            return sendAppend(leader, f)
        }
        leader.matchIndex[f] = maxOf(leader.matchIndex[f], msg.matchIndex)
        leader.nextIndex[f] = leader.matchIndex[f] + 1
        val old = leader.commitIndex
        val now = majorityCommit(leader.matchIndex, leader::termAt, leader.term, old, Bug.OLD_TERM_COMMIT in bugs)
        if (now > old) {
            leader.commitIndex = now
            for (i in old + 1..now) check.onCommit(i, leader.log[i - 1])
            apply(leader)
        }
    }

    private fun apply(node: Node) {
        while (node.lastApplied < node.commitIndex) {
            node.lastApplied++
            val entry = node.log[node.lastApplied - 1]
            val result = node.kv.apply(entry.cmd)
            check.onApply(node.id, node.lastApplied, entry)
            val client = node.waiting.remove(node.lastApplied)
            if (client != null && node.role == Role.LEADER)
                send(node.id, client, ClientReply(entry.cmd.seq, -1, true, result, node.id))
        }
    }

    private fun becomeLeader(node: Node) {
        node.role = Role.LEADER
        note("n${node.id + 1} is leader of term ${node.term}")
        check.onLeader(node.term, node.id, node.log.toList())
        node.log += Entry(node.term, Command(-1, 0, "noop"))     // §8: commit an entry from this term at once
        node.nextIndex.fill(node.lastIndex())                     // just after the last entry before the no-op
        node.matchIndex.fill(0)
        node.matchIndex[node.id] = node.lastIndex()
        heartbeats(node, node.term)
    }

    private fun sendAppend(leader: Node, peer: Int) {
        val prev = leader.nextIndex[peer] - 1
        val entries = leader.log.subList(prev, leader.log.size).toList()    // a copy: the log keeps growing
        send(leader.id, peer, AppendEntries(leader.term, leader.id, prev, leader.termAt(prev), entries, leader.commitIndex))
    }

    private fun heartbeats(node: Node, term: Long) {
        if (!alive(node) || node.role != Role.LEADER || node.term != term) return
        for (peer in 0 until n) if (peer != node.id) sendAppend(node, peer)
        world.schedule(50) { heartbeats(node, term) }
    }

    private fun onClientRequest(node: Node, req: ClientRequest) {
        val client = n + req.cmd.client
        if (node.role != Role.LEADER) {
            send(node.id, client, ClientReply(req.cmd.seq, req.attempt, false, "", node.leaderHint))
            return
        }
        node.log += Entry(node.term, req.cmd)
        node.matchIndex[node.id] = node.lastIndex()
        node.waiting[node.lastIndex()] = client
        for (peer in 0 until n) if (peer != node.id) sendAppend(node, peer)
    }

    /** For scripted tests: hand a command straight to node [id]. Only a leader accepts it. */
    fun propose(id: Int, op: String): Boolean {
        val node = nodes[id]
        if (!up[id] || node.role != Role.LEADER) return false
        node.log += Entry(node.term, Command(-1, 0, op))
        node.matchIndex[id] = node.lastIndex()
        return true
    }

    fun start() {
        for (node in nodes) resetTimer(node)
        for (c in clients) c.next()
    }

    fun crash(id: Int) { up[id] = false; note("n${id + 1} crashes") }

    fun restart(id: Int) {
        if (Bug.FORGET_VOTE in bugs) disks[id].votedFor = null    // the bug: votedFor was never written to disk
        nodes[id] = Node(id, disks[id], n, Bug.NO_DEDUP !in bugs) // fresh volatile state, same disk
        up[id] = true
        note("n${id + 1} restarts in term ${disks[id].term}")
        resetTimer(nodes[id])
    }

    fun partition(side: Set<Int>) { world.partition(side, n); note("partition $side") }
    fun heal() { world.heal(); note("heal") }
    fun leader(): Node? = nodes.filter { up[it.id] && it.role == Role.LEADER }.maxByOrNull { it.term }

    /** Run to [timeMs], checking Log Matching every 50 ms of virtual time. */
    fun runUntil(timeMs: Long) {
        while (world.now < timeMs) {
            world.runUntil(minOf(timeMs, world.now + 50))
            check.checkLogMatching(nodes.map { it.log })
        }
    }

    /** A client with one request in flight: on a timeout it tries a random server, on a redirect the hinted one. */
    inner class Client(val id: Int) {
        var seq = 0
        var pending: Command? = null
        var active = true
        private var target = 0
        private var attempt = 0
        val results = mutableListOf<String>()       // the result of each acknowledged command, in order

        fun next() {
            if (!active) return
            seq++
            pending = Command(id, seq, "add k$id 1")
            target = world.rnd.nextInt(n)
            transmit()
        }

        private fun transmit() {
            val cmd = pending ?: return
            val mine = ++attempt
            send(n + id, target, ClientRequest(cmd, mine))
            world.schedule(100) {
                if (attempt == mine && pending === cmd) { retries++; target = world.rnd.nextInt(n); transmit() }
            }
        }

        fun receive(r: ClientReply) {
            val cmd = pending ?: return
            if (r.seq != cmd.seq) return
            if (r.ok) {
                results += r.result
                pending = null
                world.schedule(5) { next() }
            } else if (r.attempt == attempt) {        // ignore duplicated or late redirects
                redirects++
                attempt++
                target = r.leaderHint ?: world.rnd.nextInt(n)
                world.schedule(5) { transmit() }
            }
        }
    }
}
