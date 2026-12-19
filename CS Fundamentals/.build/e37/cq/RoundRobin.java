import java.util.ArrayDeque;

public class RoundRobin {
    record Task(String name, int steps) {}

    public static void main(String[] args) {
        var ready = new ArrayDeque<Task>();
        ready.add(new Task("A", 3));
        ready.add(new Task("B", 1));
        ready.add(new Task("C", 2));
        var trace = new StringBuilder();
        while (!ready.isEmpty()) {
            Task t = ready.poll();                    // run one step, then yield
            trace.append(t.name());
            if (t.steps() > 1) ready.add(new Task(t.name(), t.steps() - 1));
        }
        System.out.println(trace);
    }
}
