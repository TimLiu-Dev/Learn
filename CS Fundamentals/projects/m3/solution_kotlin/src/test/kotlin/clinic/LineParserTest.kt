package clinic

import java.io.File
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals

/** Differential tests: the fast parser against the patient's regex parser. */
class LineParserTest {
    private val valid = listOf(
        "2026-03-02T10:00:00.250Z 10.0.0.1 u0001 GET /api/orders/42?x=1 200 87 5120",
        "2026-03-02T23:59:59.999Z 10.0.0.2 - DELETE /api/cart/7/items/9 204 30 -",
        "2028-02-29T00:00:00.000Z 10.0.0.3 u0003 POST / 201 1234567 +42",
    )

    private fun assertSameAsReference(line: String) {
        assertEquals(ReferenceParser.parse(line), LineParser().parse(line)?.fields(), "line: \"$line\"")
    }

    @Test
    fun `accepts and rejects exactly what the regex does on the provided logs`() {
        val logs = File("data/edge").listFiles()!!.toList() + File("data/small.log")
        for (log in logs) log.readLines().forEach(::assertSameAsReference)
    }

    @Test
    fun `agrees with the regex on 50,000 randomly damaged lines`() {
        val random = Random(42)
        val alphabet = " \t\u000B\u000C-:.TZ/?0123456789AZaz+"
        repeat(50_000) {
            val chars = StringBuilder(valid[random.nextInt(valid.size)])
            repeat(1 + random.nextInt(3)) {
                val i = random.nextInt(chars.length)
                when (random.nextInt(3)) {
                    0 -> chars.deleteCharAt(i)
                    1 -> chars.insert(i, alphabet[random.nextInt(alphabet.length)])
                    else -> chars.setCharAt(i, alphabet[random.nextInt(alphabet.length)])
                }
            }
            assertSameAsReference(chars.toString())
        }
    }

    @Test
    fun `impossible dates and times are malformed, as Instant parse says`() {
        assertSameAsReference("2026-02-30T10:00:00.000Z 10.0.0.1 u0001 GET /a 200 1 1")
        assertSameAsReference("2026-03-02T25:00:00.000Z 10.0.0.1 u0001 GET /a 200 1 1")
        assertSameAsReference("2026-03-02T23:59:60.000Z 10.0.0.1 u0001 GET /a 200 1 1")
        assertSameAsReference("2026-03-02T24:00:00.000Z 10.0.0.1 u0001 GET /a 200 1 1")
    }

    @Test
    fun `endpoints match the regex replacement`() {
        val paths = listOf("/", "/123", "/a/123/", "/a/12b", "/a//7", "/s?id=/123", "/v2/9/x/0007?q", "/static/app.3f9a2c1e.js")
        for (p in paths) assertEquals(ReferenceParser.endpointOf("GET", p), endpointOf("GET", p), "path $p")
    }
}
