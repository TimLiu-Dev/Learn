package clinic

import kotlin.test.Test
import kotlin.test.assertEquals

class AnalyzerTest {
    private fun line(time: String, user: String, path: String, latency: Int) =
        "2026-03-02T$time.000Z 10.0.0.1 $user GET $path 200 $latency 10"

    @Test
    fun `nearest rank percentile, including when p times n is a multiple of 100`() {
        assertEquals(10, percentile(intArrayOf(10, 20), 50))
        assertEquals(30, percentile(intArrayOf(10, 20, 30, 40, 50), 50))
        assertEquals(50, percentile(intArrayOf(10, 20, 30, 40, 50), 95))
    }

    @Test
    fun `sessions compare with the previous request in file order, and exactly 30 minutes is the same session`() {
        val a = Analyzer()
        listOf(
            line("10:00:00", "u1", "/a", 1), line("09:00:00", "u1", "/a", 1), line("09:20:00", "u1", "/a", 1),
            line("08:00:00", "u2", "/a", 1), line("08:30:00", "u2", "/a", 1), line("09:00:01", "u2", "/a", 1),
        ).forEach(a::add)
        val stats = a.finish()

        assertEquals(listOf("u2" to 2, "u1" to 1), stats.topUsers)
        assertEquals("2026-03-02T08:00:00.000Z", stats.firstTimestamp)
    }

    @Test
    fun `equal latencies keep file order in the slowest list`() {
        val a = Analyzer()
        repeat(12) { a.add(line("10:%02d:00".format(it), "u1", "/p$it", 500)) }
        a.add(line("11:00:00", "u1", "/slow", 900))

        assertEquals(listOf(13, 1, 2, 3, 4, 5, 6, 7, 8, 9), a.finish().slowest.map { it.lineNo })
    }

    @Test
    fun `endpoints with equal counts sort by name`() {
        val a = Analyzer()
        listOf("/zeta", "/alpha", "/mid").forEach { a.add(line("10:00:00", "u1", it, 5)) }

        assertEquals(listOf("GET /alpha", "GET /mid", "GET /zeta"), a.finish().endpoints.map { it.endpoint })
    }
}
