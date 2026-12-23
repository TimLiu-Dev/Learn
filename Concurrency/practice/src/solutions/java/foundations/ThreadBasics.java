package foundations;

import java.util.ArrayList;
import java.util.List;

public class ThreadBasics {

    /** One step of repeated work. It may block, so it may be interrupted. */
    public interface Step {
        void run() throws InterruptedException;
    }

    /** Runs every task on its own thread and returns only when all have finished. */
    public static void runAll(List<Runnable> tasks) throws InterruptedException {
        List<Thread> threads = new ArrayList<>();
        for (Runnable task : tasks) {
            Thread t = new Thread(task);
            t.start();
            threads.add(t);
        }
        for (Thread t : threads) t.join();
    }

    /** Repeats step until the returned thread is interrupted, then calls onStopped once. */
    public static Thread startPoller(Step step, Runnable onStopped) {
        Thread t = new Thread(() -> {
            try {
                while (!Thread.currentThread().isInterrupted()) step.run();
            } catch (InterruptedException e) {
                // Interrupted while blocked: leaving the loop is the correct response.
            } finally {
                onStopped.run();
            }
        }, "poller");
        t.start();
        return t;
    }
}
