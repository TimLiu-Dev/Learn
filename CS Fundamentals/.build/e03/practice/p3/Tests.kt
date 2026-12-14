import java.util.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MatchingTest {
    // The oracle: the biggest matching, by trying every choice for every person.
    private fun brute(p: Int, left: Int, edges: List<Pair<Int, Int>>, used: Set<Int>): Int {
        if (p == left) return 0
        var best = brute(p + 1, left, edges, used)                       // p gets nothing
        for ((q, j) in edges) if (q == p && j !in used) best = maxOf(best, 1 + brute(p + 1, left, edges, used + j))
        return best
    }

    @Test fun `no edges, no matches`() {
        assertEquals(listOf(-1, -1), maxMatching(2, 2, emptyList()).toList())
    }

    @Test fun `Ben's only job forces Ana, Chen and Dee to move`() {
        // Ana: backend 0 or mobile 1; Ben: backend; Chen: mobile or data 2; Dee: data or ops 3.
        val edges = listOf(0 to 0, 0 to 1, 1 to 0, 2 to 1, 2 to 2, 3 to 2, 3 to 3)
        assertEquals(listOf(1, 0, 2, 3), maxMatching(4, 4, edges).toList())
    }

    @Test fun `two people, one job`() {
        val job = maxMatching(2, 1, listOf(0 to 0, 1 to 0)).toList()
        assertEquals("exactly one of them gets job 0", 1, job.count { it == 0 })
    }

    @Test fun `largest possible on 200 random graphs`() {
        val rnd = Random(3)
        repeat(200) { t ->
            val left = 1 + rnd.nextInt(5); val right = 1 + rnd.nextInt(5)
            val edges = List(rnd.nextInt(10)) { rnd.nextInt(left) to rnd.nextInt(right) }.distinct()
            val job = maxMatching(left, right, edges)
            for (p in 0 until left) if (job[p] != -1) assertTrue("graph $t: $p can't do ${job[p]}", (p to job[p]) in edges)
            val given = job.filter { it != -1 }
            assertEquals("graph $t: a job was given twice: ${job.toList()}", given.size, given.toSet().size)
            assertEquals("graph $t $edges: size", brute(0, left, edges, emptySet()), given.size)
        }
    }
}
