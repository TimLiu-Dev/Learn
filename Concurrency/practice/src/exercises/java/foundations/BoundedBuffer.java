package foundations;

import java.util.ArrayDeque;
import java.util.Queue;

/** put() waits while full, take() waits while empty. */
public class BoundedBuffer<T> {
    private final Queue<T> items = new ArrayDeque<>();
    private final int capacity;

    public BoundedBuffer(int capacity) {
        this.capacity = capacity;
    }

    // TODO: wait while full, and wake waiting threads after adding
    public synchronized void put(T item) throws InterruptedException {
        items.add(item);
    }

    // TODO: wait while empty, and wake waiting threads after removing
    public synchronized T take() throws InterruptedException {
        return items.poll();
    }
}
