package chat;

import java.util.ArrayDeque;
import java.util.concurrent.locks.Condition;
import java.util.concurrent.locks.ReentrantLock;

/**
 * The frames waiting to go to one subscriber, drained by that subscriber's own writer.
 * offer() never blocks: a full outbox means the subscriber is too slow, and the caller decides what to do.
 */
public final class Outbox {
    private final int capacity;
    private final ReentrantLock lock = new ReentrantLock();
    private final Condition ready = lock.newCondition();
    private final ArrayDeque<String> items = new ArrayDeque<>();
    private boolean closed = false;

    public Outbox(int capacity) {
        this.capacity = capacity;
    }

    /** false = full. After close() frames are dropped quietly and this returns true. */
    public boolean offer(String item) {
        lock.lock();
        try {
            if (closed) return true;
            if (items.size() >= capacity) return false;
            items.addLast(item);
            ready.signal();
            return true;
        } finally {
            lock.unlock();
        }
    }

    /**
     * Ends the outbox: {@code last} (if not null) becomes the final item, even past capacity.
     * {@code dropQueued} discards what's waiting first (for a slow consumer, whose backlog is the problem).
     * Returns false if it was already closed, so callers can run their cleanup exactly once.
     */
    public boolean close(String last, boolean dropQueued) {
        lock.lock();
        try {
            if (closed) return false;
            closed = true;
            if (dropQueued) items.clear();
            if (last != null) items.addLast(last);
            ready.signalAll();
            return true;
        } finally {
            lock.unlock();
        }
    }

    /** Blocks until an item is ready. null = closed and fully drained. */
    public String take() throws InterruptedException {
        lock.lock();
        try {
            while (items.isEmpty() && !closed) ready.await();
            return items.pollFirst();
        } finally {
            lock.unlock();
        }
    }

    public boolean isEmpty() {
        lock.lock();
        try {
            return items.isEmpty();
        } finally {
            lock.unlock();
        }
    }

    public boolean isClosed() {
        lock.lock();
        try {
            return closed;
        } finally {
            lock.unlock();
        }
    }
}
