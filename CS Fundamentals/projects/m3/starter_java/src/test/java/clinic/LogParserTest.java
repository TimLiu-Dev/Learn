package clinic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;

class LogParserTest {

    @Test
    void parsesEveryFieldOfARequestLine() {
        LogLine line = LogParser.parse("2026-03-02T10:00:00.250Z 10.0.0.1 u0001 GET /api/orders/42?x=1 200 87 5120");

        assertEquals("2026-03-02T10:00:00.250Z", line.timestamp());
        assertEquals("u0001", line.user());
        assertEquals("/api/orders/42?x=1", line.path());
        assertEquals(87, line.latencyMs());
        assertEquals(5120L, line.bytes());
    }

    @Test
    void aTruncatedLineIsNotARequest() {
        assertNull(LogParser.parse("2026-03-02T10:00:01.000Z 10.0.0.1 u0001 GET"));
    }

    @Test
    void numericPathSegmentsBecomeIdAndTheQueryStringIsDropped() {
        assertEquals("GET /api/orders/{id}/items", LogParser.endpointOf("GET", "/api/orders/42/items?page=2"));
    }
}
