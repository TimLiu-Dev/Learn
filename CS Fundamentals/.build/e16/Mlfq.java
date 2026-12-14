import java.util.*;
import java.util.stream.*;

// MLFQ with three queues: does a long CPU-bound job starve behind two chatty ones?
public class Mlfq {
    static class Task {
        final String name; final int arrival, burst, io;
        int work, level = 0, used = 0, sinceIo = 0, blockedUntil = -1, ran = 0;
        Task(String name, int arrival, int work, int burst, int io) {
            this.name = name; this.arrival = arrival; this.work = work; this.burst = burst; this.io = io;
        }
    }

    // rule4 = true: count every tick toward the allotment (OSTEP Rule 4).
    // rule4 = false: giving up the CPU before the allotment resets it (old Rules 4a/4b).
    static String mlfq(Integer boostEvery, boolean rule4) {
        int allotment = 10, until = 400;
        List<Task> tasks = List.of(
            new Task("A", 0, 300, Integer.MAX_VALUE, 0),   // CPU-bound, never does I/O
            new Task("B", 100, 10_000, 9, 1),              // runs 9 ticks, then 1 tick of I/O, forever
            new Task("C", 100, 10_000, 9, 1));
        List<ArrayDeque<Task>> queues = List.of(new ArrayDeque<>(), new ArrayDeque<>(), new ArrayDeque<>());
        for (int t = 0; t < until; t++) {
            for (Task k : tasks) if (k.arrival == t || k.blockedUntil == t) queues.get(k.level).addLast(k);
            if (boostEvery != null && t > 0 && t % boostEvery == 0) {      // Rule 5: everyone to the top
                List<Task> all = queues.stream().flatMap(Collection::stream).toList();
                queues.forEach(ArrayDeque::clear);
                for (Task k : all) { k.level = 0; k.used = 0; queues.get(0).addLast(k); }
            }
            ArrayDeque<Task> q = queues.stream().filter(x -> !x.isEmpty()).findFirst().orElse(null);
            if (q == null) continue;                                     // Rule 1: highest queue wins
            Task task = q.removeFirst();                                 // Rule 2: round robin within it
            task.work--; task.used++; task.sinceIo++;
            if (t >= 100) task.ran++;
            if (task.work == 0) continue;
            if (task.used == allotment) {                                // allotment spent: move down
                task.level = Math.min(task.level + 1, 2); task.used = 0;
                queues.get(task.level).addLast(task);
            } else if (task.sinceIo == task.burst) {                     // gives up the CPU for I/O
                task.sinceIo = 0; task.blockedUntil = t + 1 + task.io;
                if (!rule4) task.used = 0;                               // Rule 4b: allotment reset
            } else {
                q.addFirst(task);                                        // keeps running
            }
        }
        return tasks.stream().map(k -> k.name + "=" + k.ran).collect(Collectors.joining("  "));
    }

    public static void main(String[] args) {
        System.out.println("CPU ticks received in t=100..399 (300 ticks in all)");
        System.out.println("rules 4a/4b, no boost:   " + mlfq(null, false));
        System.out.println("rules 4a/4b, boost 100:  " + mlfq(100, false));
        System.out.println("rule 4, no boost:        " + mlfq(null, true));
        System.out.println("rule 4, boost 100:       " + mlfq(100, true));
    }
}
