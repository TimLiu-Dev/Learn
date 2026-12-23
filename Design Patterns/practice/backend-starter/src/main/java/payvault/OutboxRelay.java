package payvault;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Exercise 5 - Lesson 29: publish at least once and in order.
 * Mark a row only AFTER publish() returned. If publish() throws, stop and keep that row for the next run.
 * "for update skip locked" lets two relays run without sending the same row at the same time.
 */
@Component
public class OutboxRelay {
    /** Stands in for a Kafka producer that waits for the acknowledgement. */
    public interface Publisher { void publish(String eventId, String payload); }

    private final JdbcClient db;

    public OutboxRelay(JdbcClient db) { this.db = db; }

    /** Returns how many events were published. */
    @Transactional
    public int publishPending(Publisher publisher) {
        throw new UnsupportedOperationException("TODO: read, publish, then mark");
    }
}
