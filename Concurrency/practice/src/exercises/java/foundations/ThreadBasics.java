package foundations;

import java.util.List;

public class ThreadBasics {

    /** One step of repeated work. It may block, so it may be interrupted. */
    public interface Step {
        void run() throws InterruptedException;
    }

    /** Runs every task on its own thread and returns only when all have finished. */
    public static void runAll(List<Runnable> tasks) throws InterruptedException {
        // TODO: this runs everything one after another on the caller's thread
        for (Runnable task : tasks) task.run();
    }

    /** Repeats step until the returned thread is interrupted, then calls onStopped once. */
    public static Thread startPoller(Step step, Runnable onStopped) {
        Thread t = new Thread(() -> {
            // TODO: this swallows the interrupt and never stops
            while (true) {
                try {
                    step.run();
                } catch (InterruptedException e) {
                    // ignored
                }
            }
        }, "poller");
        t.setDaemon(true); // keeps the broken version from hanging the test run
        t.start();
        return t;
    }
}
