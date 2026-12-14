package runner;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.util.List;
import org.junit.jupiter.api.Test;

class EventsTest {
    private long now = 0;
    private final ByteArrayOutputStream buffer = new ByteArrayOutputStream();
    private final Events events = new Events(new PrintStream(buffer, true), () -> now);

    private List<String> lines() {
        return buffer.toString().lines().toList();
    }

    @Test
    void printsMillisecondsSinceCreationWithAtLeastFourDigits() {
        now = 7_400_000;
        events.emit("queued a");
        now = 12_345_000_000L;
        events.emit("queued b");
        assertEquals(List.of("t=0007 queued a", "t=12345 queued b"), lines());
    }

    @Test
    void noAttemptStartsAfterShutdown() {
        assertTrue(events.startAttempt("a", 1));
        assertTrue(events.beginShutdown());
        assertFalse(events.startAttempt("b", 1));
        assertFalse(events.beginShutdown(), "shutdown is printed once");
        assertEquals(List.of("t=0000 start a attempt=1", "t=0000 shutdown"), lines());
    }

    @Test
    void nothingCanFollowTheSummary() {
        events.summary("summary total=0");
        assertFalse(events.beginShutdown());
        assertEquals(List.of("t=0000 summary total=0"), lines());
    }
}
