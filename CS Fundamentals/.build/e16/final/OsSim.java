// OsSim: a scheduler + pager simulator with comparison tables.
//   java OsSim.java sched <workload file> [quantum]   lines: name arrival length
//   java OsSim.java page  <reference file> <frames>   page numbers separated by spaces or newlines
//   java OsSim.java test                              hand-computed OSTEP examples
import java.io.IOException;
import java.nio.file.*;
import java.util.*;

public class OsSim {
    record Job(String name, int arrival, int length) {}
    record Metrics(double turnaround, double response) {}

    // policy: FIFO, SJF, STCF or RR
    static Metrics schedule(List<Job> jobs, String policy, int quantum) {
        Map<Job, Integer> left = new HashMap<>(), first = new HashMap<>(), done = new HashMap<>();
        jobs.forEach(j -> left.put(j, j.length()));
        List<Job> ready = new ArrayList<>();
        Job current = null;
        int slice = 0, t = 0;
        while (done.size() < jobs.size()) {
            for (Job j : jobs) if (j.arrival() == t) ready.add(j);
            if (policy.equals("RR") && current != null && slice == quantum) { ready.remove(current); ready.add(current); current = null; }
            Job next = switch (policy) {
                case "FIFO", "RR" -> current != null ? current : ready.isEmpty() ? null : ready.get(0);
                case "SJF" -> current != null ? current : ready.stream().min(Comparator.comparingInt(Job::length)).orElse(null);
                case "STCF" -> ready.stream().min(Comparator.comparingInt(left::get)).orElse(null);
                default -> throw new IllegalArgumentException("unknown policy " + policy);
            };
            if (next == null) { t++; continue; }
            if (next != current) slice = 0;
            current = next;
            first.putIfAbsent(next, t);
            left.merge(next, -1, Integer::sum);
            t++; slice++;
            if (left.get(next) == 0) { done.put(next, t); ready.remove(next); current = null; }
        }
        return new Metrics(jobs.stream().mapToInt(j -> done.get(j) - j.arrival()).average().orElse(0),
                           jobs.stream().mapToInt(j -> first.get(j) - j.arrival()).average().orElse(0));
    }

    // policy: FIFO, LRU, OPT or CLOCK; returns the number of hits
    static int hits(List<Integer> refs, int frames, String policy) {
        List<Integer> mem = new ArrayList<>();               // FIFO: arrival order; LRU: recency order
        Map<Integer, Boolean> use = new HashMap<>();         // CLOCK's use bits, mem is the circle
        int hand = 0, hits = 0;
        for (int i = 0; i < refs.size(); i++) {
            Integer p = refs.get(i);
            if (mem.contains(p)) {
                hits++;
                if (policy.equals("LRU")) { mem.remove(p); mem.add(p); }   // remove(Object), not remove(index)
                use.put(p, true);
                continue;
            }
            if (mem.size() < frames) { mem.add(p); use.put(p, true); continue; }
            switch (policy) {
                case "FIFO", "LRU" -> { mem.remove(0); mem.add(p); }
                case "OPT" -> {
                    List<Integer> future = refs.subList(i + 1, refs.size());
                    mem.remove(Collections.max(mem, Comparator.comparingInt(q -> {
                        int at = future.indexOf(q);
                        return at < 0 ? Integer.MAX_VALUE : at;
                    })));
                    mem.add(p);
                }
                case "CLOCK" -> {
                    while (use.get(mem.get(hand))) { use.put(mem.get(hand), false); hand = (hand + 1) % frames; }
                    use.remove(mem.get(hand)); mem.set(hand, p); use.put(p, true); hand = (hand + 1) % frames;
                }
                default -> throw new IllegalArgumentException("unknown policy " + policy);
            }
        }
        return hits;
    }

    static List<Job> readJobs(String path) throws IOException {
        List<Job> jobs = new ArrayList<>();
        for (String line : Files.readAllLines(Path.of(path))) {
            String s = line.split("#", 2)[0].trim();
            if (s.isEmpty()) continue;
            String[] f = s.split("\\s+");
            jobs.add(new Job(f[0], Integer.parseInt(f[1]), Integer.parseInt(f[2])));
        }
        return jobs;
    }

    static List<Integer> readRefs(String path) throws IOException {
        String s = Files.readString(Path.of(path)).split("#", 2)[0].trim();
        return Arrays.stream(s.split("\\s+")).map(Integer::parseInt).toList();
    }

    static void schedTable(List<Job> jobs, int quantum) {
        System.out.printf("%-8s %14s %14s%n", "policy", "avg turnaround", "avg response");
        for (String p : List.of("FIFO", "SJF", "STCF", "RR")) {
            Metrics m = schedule(jobs, p, quantum);
            System.out.printf("%-8s %14.2f %14.2f%n", p.equals("RR") ? "RR q=" + quantum : p, m.turnaround(), m.response());
        }
    }

    static void pageTable(List<Integer> refs, int frames) {
        System.out.printf("%-8s %6s %6s %9s%n", "policy", "hits", "misses", "hit rate");
        for (String p : List.of("FIFO", "LRU", "OPT", "CLOCK")) {
            int h = hits(refs, frames, p);
            System.out.printf("%-8s %6d %6d %8.1f%%%n", p, h, refs.size() - h, 100.0 * h / refs.size());
        }
    }

    static boolean ok = true;

    static void check(String name, Object expected, Object actual) {
        boolean pass = expected.equals(actual);
        ok &= pass;
        System.out.println((pass ? "PASS " : "FAIL ") + name + (pass ? "" : ": expected " + expected + ", got " + actual));
    }

    static List<Job> jobs(int... arrivalLength) {
        List<Job> jobs = new ArrayList<>();
        for (int i = 0; i < arrivalLength.length; i += 2) jobs.add(new Job("J" + i / 2, arrivalLength[i], arrivalLength[i + 1]));
        return jobs;
    }

    static String fmt(Metrics m) { return String.format("%.2f/%.2f", m.turnaround(), m.response()); }

    static boolean selfTest() {
        check("ch7 FIFO A=100 B=C=10", "110.00/70.00", fmt(schedule(jobs(0, 100, 0, 10, 0, 10), "FIFO", 1)));
        check("ch7 SJF  A=100 B=C=10", "50.00/10.00", fmt(schedule(jobs(0, 100, 0, 10, 0, 10), "SJF", 1)));
        check("ch7 SJF, B and C late", "103.33/63.33", fmt(schedule(jobs(0, 100, 10, 10, 10, 10), "SJF", 1)));
        check("ch7 STCF, B and C late", "50.00/3.33", fmt(schedule(jobs(0, 100, 10, 10, 10, 10), "STCF", 1)));
        check("ch7 RR q=1, three 5s", "14.00/1.00", fmt(schedule(jobs(0, 5, 0, 5, 0, 5), "RR", 1)));
        check("hw Q1 FIFO 3 x 200", "400.00/200.00", fmt(schedule(jobs(0, 200, 0, 200, 0, 200), "FIFO", 1)));
        check("hw Q2 SJF 100,200,300", "333.33/133.33", fmt(schedule(jobs(0, 100, 0, 200, 0, 300), "SJF", 1)));
        check("hw Q3 RR q=1 100,200,300", "465.67/1.00", fmt(schedule(jobs(0, 100, 0, 200, 0, 300), "RR", 1)));
        List<Integer> ch22 = List.of(0, 1, 2, 0, 1, 3, 0, 3, 1, 2, 1);
        check("ch22 FIFO hits", 4, hits(ch22, 3, "FIFO"));
        check("ch22 LRU hits", 6, hits(ch22, 3, "LRU"));
        check("ch22 OPT hits", 6, hits(ch22, 3, "OPT"));
        List<Integer> belady = List.of(1, 2, 3, 4, 1, 2, 5, 1, 2, 3, 4, 5);
        check("Belady FIFO 3 frames: 9 faults", 9, belady.size() - hits(belady, 3, "FIFO"));
        check("Belady FIFO 4 frames: 10 faults", 10, belady.size() - hits(belady, 4, "FIFO"));
        return ok;
    }

    public static void main(String[] args) throws IOException {
        String mode = args.length > 0 ? args[0] : "";
        switch (mode) {
            case "sched" -> schedTable(readJobs(args[1]), args.length > 2 ? Integer.parseInt(args[2]) : 1);
            case "page" -> pageTable(readRefs(args[1]), Integer.parseInt(args[2]));
            case "test" -> { if (!selfTest()) System.exit(1); }
            default -> { System.err.println("usage: OsSim sched FILE [quantum] | page FILE FRAMES | test"); System.exit(2); }
        }
    }
}
