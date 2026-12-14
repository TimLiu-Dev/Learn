import java.util.*;
import java.util.stream.*;

// Four schedulers on one simulated CPU, one tick = one time unit.
public class Sched {
    record Job(String name, int arrival, int length) {}

    sealed interface Policy permits Fifo, Sjf, Stcf, Rr {}
    record Fifo() implements Policy {}
    record Sjf() implements Policy {}                 // shortest job first, never preempts
    record Stcf() implements Policy {}                // shortest time-to-completion first, preempts
    record Rr(int quantum) implements Policy {}

    record Result(Job job, int firstRun, int completion) {
        int turnaround() { return completion - job.arrival(); }
        int response() { return firstRun - job.arrival(); }
    }
    record Run(List<Result> results, String timeline) {}

    static Run simulate(List<Job> jobs, Policy policy) {
        Map<Job, Integer> left = new HashMap<>();
        jobs.forEach(j -> left.put(j, j.length()));
        Map<Job, Integer> first = new HashMap<>(), done = new HashMap<>();
        List<Job> ready = new ArrayList<>();          // the run queue, in arrival order
        StringBuilder timeline = new StringBuilder();
        Job current = null;
        int slice = 0, t = 0;
        while (done.size() < jobs.size()) {
            for (Job j : jobs) if (j.arrival() == t) ready.add(j);
            if (policy instanceof Rr rr && current != null && slice == rr.quantum()) {
                ready.remove(current); ready.add(current);   // time slice used up: back of the queue
                current = null;
            }
            Comparator<Job> byLength = Comparator.comparingInt(Job::length);
            Comparator<Job> byLeft = Comparator.comparingInt(left::get);
            Job next = switch (policy) {
                case Fifo f -> current != null ? current : ready.stream().findFirst().orElse(null);
                case Sjf s -> current != null ? current : ready.stream().min(byLength).orElse(null);
                case Stcf s -> ready.stream().min(byLeft).orElse(null);
                case Rr r -> current != null ? current : ready.stream().findFirst().orElse(null);
            };
            if (next == null) { t++; continue; }       // nothing ready: the CPU idles
            if (next != current) { timeline.append(" ").append(next.name()).append("@").append(t); slice = 0; }
            current = next;
            first.putIfAbsent(next, t);
            left.merge(next, -1, Integer::sum);
            t++; slice++;
            if (left.get(next) == 0) { done.put(next, t); ready.remove(next); current = null; }
        }
        List<Result> results = jobs.stream().map(j -> new Result(j, first.get(j), done.get(j))).toList();
        return new Run(results, timeline.toString().trim());
    }

    static String label(Policy p) {
        return switch (p) {
            case Fifo f -> "FIFO"; case Sjf s -> "SJF"; case Stcf s -> "STCF";
            case Rr r -> "RR q=" + r.quantum();
        };
    }

    static void report(String title, List<Job> jobs, List<Policy> policies) {
        System.out.println("== " + title);
        for (Policy p : policies) {
            Run run = simulate(jobs, p);
            double ta = run.results().stream().mapToInt(Result::turnaround).average().orElse(0);
            double rs = run.results().stream().mapToInt(Result::response).average().orElse(0);
            List<String> parts = new ArrayList<>(List.of(run.timeline().split(" ")));
            if (parts.size() > 6) { parts = new ArrayList<>(parts.subList(0, 6)); parts.add("…"); }
            System.out.printf("%-6s turnaround %6.2f  response %6.2f   %s%n", label(p), ta, rs, String.join(" ", parts));
        }
    }

    public static void main(String[] args) {
        var big = List.of(new Job("A", 0, 100), new Job("B", 0, 10), new Job("C", 0, 10));
        report("A=100 B=10 C=10, all arrive at 0", big, List.of(new Fifo(), new Sjf()));
        var late = List.of(new Job("A", 0, 100), new Job("B", 10, 10), new Job("C", 10, 10));
        report("same jobs, B and C arrive at 10", late, List.of(new Sjf(), new Stcf()));
        var three = List.of(new Job("A", 0, 5), new Job("B", 0, 5), new Job("C", 0, 5));
        report("three 5-tick jobs", three, List.of(new Sjf(), new Rr(1)));
    }
}
