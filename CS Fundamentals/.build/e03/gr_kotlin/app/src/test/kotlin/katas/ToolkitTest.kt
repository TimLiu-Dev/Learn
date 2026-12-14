package katas

import java.util.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class ToolkitTest {
    private val rnd = Random(3)                           // seeded: every run sees the same cases

    @Test fun `Floyd-Warshall agrees with Dijkstra from every vertex on 200 random graphs`() {
        repeat(200) { t ->
            val n = 1 + rnd.nextInt(8)
            val edges = List(rnd.nextInt(20)) { Edge(rnd.nextInt(n), rnd.nextInt(n), rnd.nextInt(10)) }
            val all = allPairs(n, edges)
            for (s in 0 until n) assertEquals(dijkstra(n, edges, s), all[s], "graph $t from $s: $edges")
        }
    }

    @Test fun `negative edges are fine`() {
        val roads = listOf(Edge(0, 1, 4), Edge(0, 2, 1), Edge(2, 1, 2), Edge(1, 2, -1),
            Edge(1, 3, 1), Edge(2, 3, 5), Edge(3, 0, 2), Edge(4, 0, 7))
        assertEquals(listOf(7, 10, 8, 11, 0), allPairs(5, roads)[4])
        assertEquals(listOf(3, 0, -1, 1, null), allPairs(5, roads)[1])
    }

    @Test fun `a negative cycle is rejected`() {
        assertFailsWith<IllegalArgumentException> { allPairs(2, listOf(Edge(0, 1, 1), Edge(1, 0, -2))) }
    }

    @Test fun `A-star matches Dijkstra on 200 random grids and expands no more`() {
        repeat(200) { t ->
            val grid = List(8) { String(CharArray(12) { if (rnd.nextInt(10) < 3) '#' else '.' }) }
            val s = rnd.nextInt(8) to rnd.nextInt(12)
            val g = rnd.nextInt(8) to rnd.nextInt(12)
            if (grid[s.first][s.second] == '#' || grid[g.first][g.second] == '#') return@repeat
            val a = gridRoute(grid, s, g)
            val d = gridRoute(grid, s, g, heuristic = false)
            assertEquals(d?.dist, a?.dist, "grid $t ${grid.joinToString("/")} from $s to $g")
            if (a != null && d != null) assertTrue(a.expanded <= d.expanded, "grid $t: a-star ${a.expanded} > dijkstra ${d.expanded}")
        }
    }

    @Test fun `tinyFN carries 4`() {
        val net = FlowNetwork(6)
        for ((u, v, c) in listOf(Triple(0, 1, 2), Triple(0, 2, 3), Triple(1, 3, 3), Triple(1, 4, 1),
            Triple(2, 3, 1), Triple(2, 4, 1), Triple(3, 5, 2), Triple(4, 5, 3))) net.add(u, v, c)
        assertEquals(4, net.maxFlow(0, 5))
        assertEquals(setOf(0, 2), net.sourceSide(0))
    }

    @Test fun `max flow equals the brute-force min cut on 200 random networks`() {
        repeat(200) { t ->
            val n = 2 + rnd.nextInt(5)
            val cap = Array(n) { IntArray(n) }
            val net = FlowNetwork(n)
            repeat(rnd.nextInt(12)) {
                val u = rnd.nextInt(n); val v = rnd.nextInt(n); val c = 1 + rnd.nextInt(5)
                if (u != v) { cap[u][v] += c; net.add(u, v, c) }
            }
            fun cut(side: Set<Int>) = side.sumOf { u -> (0 until n).filter { it !in side }.sumOf { cap[u][it] } }
            // Every set holding the source (0) and not the sink (n - 1) is a cut.
            val best = (0 until (1 shl n)).filter { it and 1 == 1 && (it shr (n - 1)) and 1 == 0 }
                .minOf { m -> cut((0 until n).filter { (m shr it) and 1 == 1 }.toSet()) }
            val flow = net.maxFlow(0, n - 1)
            assertEquals(best, flow, "network $t")
            assertEquals(flow, cut(net.sourceSide(0)), "network $t: the residual cut")
        }
    }

    @Test fun `Ben's only job forces a reshuffle`() {
        val canDo = linkedMapOf("Ana" to listOf("backend", "mobile"), "Ben" to listOf("backend"),
            "Chen" to listOf("mobile", "data"), "Dee" to listOf("data", "ops"))
        assertEquals(mapOf("Ana" to "mobile", "Ben" to "backend", "Chen" to "data", "Dee" to "ops"), assign(canDo))
    }

    @Test fun `assignments are as big as brute force allows`() {
        fun brute(people: List<String>, canDo: Map<String, List<String>>, used: Set<String>): Int =
            if (people.isEmpty()) 0
            else maxOf(brute(people.drop(1), canDo, used),
                canDo.getValue(people[0]).filter { it !in used }.maxOfOrNull { 1 + brute(people.drop(1), canDo, used + it) } ?: 0)
        repeat(200) { t ->
            val canDo = (0 until 1 + rnd.nextInt(5)).associate { p -> "p$p" to List(rnd.nextInt(3)) { "j${rnd.nextInt(4)}" }.distinct() }
            val got = assign(canDo)
            assertTrue(got.all { (p, j) -> j in canDo.getValue(p) }, "case $t: $got")
            assertEquals(got.size, got.values.toSet().size, "case $t: a job given twice")
            assertEquals(brute(canDo.keys.toList(), canDo, emptySet()), got.size, "case $t: $canDo")
        }
    }
}
