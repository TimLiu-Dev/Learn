package com.pulseorder.support;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.*;
import java.util.function.IntConsumer;

/** Runs the same task on many threads that all start at the same moment. */
public final class Race {
    private Race() {}

    /** @return the exceptions of the tasks that failed, so {@code runners - result.size()} tasks succeeded */
    public static List<Throwable> run(int runners, IntConsumer task) throws Exception {
        var start = new CyclicBarrier(runners); // everybody waits here until the last one arrives
        var failures = new ArrayList<Throwable>();
        try (var pool = Executors.newFixedThreadPool(runners)) {
            var results = new ArrayList<Future<?>>();
            for (int i = 0; i < runners; i++) {
                int number = i;
                results.add(pool.submit(() -> {
                    start.await(10, TimeUnit.SECONDS);
                    task.accept(number);
                    return null;
                }));
            }
            for (var result : results) {
                try {
                    result.get(30, TimeUnit.SECONDS);
                } catch (ExecutionException e) {
                    failures.add(e.getCause());
                }
            }
        }
        return failures;
    }
}
