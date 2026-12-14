package clinic

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class LogParserTest {

    @Test
    fun `parses every field of a request line`() {
        val line = LogParser.parse("2026-03-02T10:00:00.250Z 10.0.0.1 u0001 GET /api/orders/42?x=1 200 87 5120")!!

        assertEquals("2026-03-02T10:00:00.250Z", line.timestamp)
        assertEquals("u0001", line.user)
        assertEquals("/api/orders/42?x=1", line.path)
        assertEquals(87, line.latencyMs)
        assertEquals(5120L, line.bytes)
    }

    @Test
    fun `a truncated line is not a request`() {
        assertNull(LogParser.parse("2026-03-02T10:00:01.000Z 10.0.0.1 u0001 GET"))
    }

    @Test
    fun `numeric path segments become {id} and the query string is dropped`() {
        assertEquals("GET /api/orders/{id}/items", LogParser.endpointOf("GET", "/api/orders/42/items?page=2"))
    }
}
