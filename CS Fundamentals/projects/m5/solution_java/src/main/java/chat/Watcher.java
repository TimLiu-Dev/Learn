package chat;

/** An SSE client watching one room. Its outbox holds ready-to-write event text. */
final class Watcher implements Subscriber {
    final Outbox outbox;

    Watcher(int maxQueue) {
        outbox = new Outbox(maxQueue);
    }

    @Override
    public void deliver(long seq, String line) {
        if (!outbox.offer("id: " + seq + "\ndata: " + line + "\n\n")) {
            outbox.close("event: error\ndata: slow_consumer\n\n", true);
        }
    }
}
