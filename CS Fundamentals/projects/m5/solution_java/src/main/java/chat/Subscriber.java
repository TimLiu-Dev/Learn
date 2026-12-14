package chat;

/** Anyone who receives a room's events: TCP members and SSE watchers. */
public interface Subscriber {
    /** Called while the room's lock is held, so it must never block. */
    void deliver(long seq, String line);
}
