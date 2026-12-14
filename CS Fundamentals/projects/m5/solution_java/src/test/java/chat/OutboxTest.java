package chat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class OutboxTest {
    @Test
    void offerRefusesWhenFullInsteadOfBlocking() {
        var box = new Outbox(2);
        assertTrue(box.offer("a"));
        assertTrue(box.offer("b"));
        assertFalse(box.offer("c"));
    }

    @Test
    void closeForASlowConsumerDropsTheBacklogAndKeepsTheFinalFrame() throws Exception {
        var box = new Outbox(2);
        box.offer("a");
        box.offer("b");
        assertTrue(box.close("ERR 503 slow_consumer", true));
        assertFalse(box.close("again", false), "only the first close counts");
        assertTrue(box.offer("late"), "dropped quietly after close");
        assertEquals("ERR 503 slow_consumer", box.take());
        assertNull(box.take());
    }

    @Test
    void aGracefulCloseDeliversWhatIsQueuedFirst() throws Exception {
        var box = new Outbox(1);
        box.offer("MSG r a hi");
        box.close("OK", false);
        assertEquals("MSG r a hi", box.take());
        assertEquals("OK", box.take());
    }
}
