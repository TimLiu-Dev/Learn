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
        var rows = db.sql("""
                select id, event_id, payload from outbox where not published
                order by id limit 100 for update skip locked""")
                .query((rs, n) -> new Row(rs.getLong("id"), rs.getString("event_id"), rs.getString("payload"))).list();
        int sent = 0;
        for (Row row : rows) {
            try {
                publisher.publish(row.eventId(), row.payload());
            } catch (RuntimeException e) {
                break; // keep the order: later events must wait
            }
            db.sql("update outbox set published = true where id = ?").param(row.id()).update();
            sent++;
        }
        return sent;
    }

    private record Row(long id, String eventId, String payload) {
    }
}
