package raft

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class RaftTest {
    companion object {
        val runs by lazy { (1L..200L).map { chaos(it) } }     // shared: 200 seeded chaos runs, computed once
    }

    private fun noViolation(property: String) = runs.forEachIndexed { i, c ->
        val v = c.check.violations.filter { it.startsWith(property) }
        assertTrue(v.isEmpty(), "seed ${i + 1}: $v")
    }

    @Test fun `election safety - at most one leader per term, over 200 chaos seeds`() = noViolation("Election Safety")

    @Test fun `log matching - same index and term means identical prefixes, checked every 50 ms`() = noViolation("Log Matching")

    @Test fun `leader completeness - every new leader holds every committed entry`() = noViolation("Leader Completeness")

    @Test fun `state machine safety - no two nodes apply different entries at one index`() = noViolation("State Machine Safety")

    @Test fun `after the chaos stops, every node converges on one log, one commit index and one KV state`() =
        runs.forEachIndexed { i, c -> assertEquals(emptyList(), converged(c), "seed ${i + 1}") }

    @Test fun `exactly once - each client's k-th acknowledged increment returned k, despite retries and duplicates`() =
        runs.forEachIndexed { i, c ->
            assertEquals(emptyList(), exactlyOnce(c), "seed ${i + 1}")
            assertTrue(c.clients.sumOf { it.results.size } > 0, "seed ${i + 1}: no progress at all")
        }

    @Test fun `figure 8 - an old-term entry on a majority is not committed until a current-term entry is`() {
        val terms = listOf(1L, 2L, 4L)                       // S1's log in Figure 8(c): index 1, 2, 3
        val termAt = { i: Int -> terms[i - 1] }
        assertEquals(1, majorityCommit(intArrayOf(3, 2, 2, 1, 1), termAt, currentTerm = 4, commitIndex = 1))
        assertEquals(2, majorityCommit(intArrayOf(3, 2, 2, 1, 1), termAt, 4, 1, anyTerm = true), "the unsafe rule")
        assertEquals(3, majorityCommit(intArrayOf(3, 3, 3, 1, 1), termAt, 4, 1), "Figure 8(e)")
    }

    @Test fun `seven nodes holding figure 7's logs converge on one log`() {
        val figure7 = listOf(
            listOf(1, 1, 1, 4, 4, 5, 5, 6, 6, 6),            // the leader for term 8
            listOf(1, 1, 1, 4, 4, 5, 5, 6, 6),               // (a)
            listOf(1, 1, 1, 4),                              // (b)
            listOf(1, 1, 1, 4, 4, 5, 5, 6, 6, 6, 6),         // (c)
            listOf(1, 1, 1, 4, 4, 5, 5, 6, 6, 6, 7, 7),      // (d)
            listOf(1, 1, 1, 4, 4, 4, 4),                     // (e)
            listOf(1, 1, 1, 2, 2, 2, 3, 3, 3, 3, 3),         // (f)
        )
        val c = Cluster(seed = 5, n = 7)
        for ((id, terms) in figure7.withIndex()) {
            terms.forEachIndexed { i, t -> c.disks[id].log += Entry(t.toLong(), Command(-1, 0, "put i${i + 1} $t")) }
            c.disks[id].term = if (id == 0) 8 else terms.last().toLong()
        }
        c.start()
        c.runUntil(3_000)
        val leader = assertNotNull(c.leader())
        assertTrue(c.nodes.all { it.log == leader.log && it.commitIndex == leader.log.size }, "${c.nodes.map { it.log.size }}")
        assertEquals(emptyList(), c.check.violations)
    }

    @Test fun `a leader cut off in a minority cannot commit, and its entry is dropped after the heal`() {
        val c = Cluster(seed = 7)
        c.start()
        c.runUntil(1_000)
        val old = assertNotNull(c.leader())
        c.partition(setOf(old.id, (0 until c.n).first { it != old.id }))
        val before = old.commitIndex
        assertTrue(c.propose(old.id, "put x 3"))           // accepted...
        c.runUntil(2_000)
        assertEquals(before, old.commitIndex)               // ...but never committed
        val fresh = assertNotNull(c.leader())
        assertTrue(fresh.term > old.term)
        c.heal()
        c.runUntil(3_000)
        assertTrue(c.nodes.none { node -> node.log.any { it.cmd.op == "put x 3" } })
    }

    @Test fun `a restarted node keeps term, vote and log, and rebuilds its KV by replaying the log`() {
        val c = Cluster(seed = 2)
        c.start()
        c.runUntil(1_000)
        val leader = assertNotNull(c.leader())
        for (v in 1..3) c.propose(leader.id, "put x$v $v")
        c.runUntil(1_500)
        val f = (0 until c.n).first { it != leader.id }
        val term = c.disks[f].term
        val vote = c.disks[f].votedFor
        val log = c.disks[f].log.toList()
        c.crash(f)
        c.restart(f)
        assertEquals(Triple(term, vote, log), Triple(c.nodes[f].term, c.disks[f].votedFor, c.nodes[f].log))
        assertEquals(0, c.nodes[f].commitIndex)             // volatile: learned again from the leader
        assertTrue(c.nodes[f].kv.data.isEmpty())
        c.runUntil(2_500)
        assertEquals(mapOf("x1" to 1L, "x2" to 2L, "x3" to 3L), c.nodes[f].kv.data)
    }

    @Test fun `one seed always replays the same history`() {
        val a = chaos(3)
        val b = chaos(3)
        assertEquals(a.history, b.history)
        assertEquals(a.world.sent, b.world.sent)
        assertNotEquals(a.history, chaos(4).history)
    }
}
