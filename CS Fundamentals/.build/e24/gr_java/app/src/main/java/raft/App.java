package raft;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.IntStream;

public class App {
    static final Faults CHAOS = new Faults(0.10, 0.10, 2, 30);

    /** 4 s of chaos (crashes, reboots, partitions) on a lossy network. Then the chaos stops: heal, restart, settle for 4 s. */
    static Cluster chaos(long seed, Set<Bug> bugs) {
        Cluster c = new Cluster(seed, 5, CHAOS, bugs, 3);
        c.start();
        for (long t = 100; t <= 4_000; t += 100) {
            c.runUntil(t);
            int victim = c.world.rnd.nextInt(c.n);
            switch (c.world.rnd.nextInt(6)) {
                case 0 -> {
                    if (!c.isUp(victim)) c.restart(victim);
                    else if (IntStream.range(0, c.n).filter(i -> !c.isUp(i)).count() < 2) c.crash(victim);
                }
                case 1 -> { if (!c.isUp(victim)) c.restart(victim); }
                case 2 -> {
                    Set<Integer> side = new LinkedHashSet<>();
                    for (int i = 0; i < c.n; i++) if (c.world.rnd.nextBoolean()) side.add(i);
                    c.partition(side);
                }
                case 3 -> c.heal();
                case 4 -> {
                    if (c.isUp(victim)) {                         // a quick reboot, 1-30 ms later
                        c.crash(victim);
                        c.world.schedule(1 + c.world.rnd.nextInt(30), () -> { if (!c.isUp(victim)) c.restart(victim); });
                    }
                }
                default -> { }
            }
        }
        for (var client : c.clients) client.active = false;
        c.world.faults = Faults.reliable();
        c.heal();
        for (int id = 0; id < c.n; id++) if (!c.isUp(id)) c.restart(id);
        c.runUntil(8_000);
        return c;
    }

    static Cluster chaos(long seed) { return chaos(seed, Set.of()); }

    /** Exactly once: each client's k-th acknowledged increment must have returned k. */
    static List<String> exactlyOnce(Cluster c) {
        List<String> out = new ArrayList<>();
        for (var client : c.clients) {
            List<String> expected = IntStream.rangeClosed(1, client.results.size()).mapToObj(Integer::toString).toList();
            if (!client.results.equals(expected))
                out.add("Exactly once: client " + client.id + " got " + client.results.subList(0, Math.min(12, client.results.size())));
        }
        return out;
    }

    /** After the chaos stops, every node holds the same log, has committed all of it, and has the same KV data. */
    static List<String> converged(Cluster c) {
        Node first = c.nodes.get(0);
        boolean same = c.nodes.stream().allMatch(nd -> nd.log().equals(first.log())
            && nd.commitIndex == first.log().size() && nd.kv.data.equals(first.kv.data));
        return same ? List.of() : List.of("Not converged: commit " + c.nodes.stream().map(nd -> nd.commitIndex).toList()
            + ", log " + c.nodes.stream().map(nd -> nd.log().size()).toList());
    }

    static List<String> verdict(Cluster c) {
        List<String> all = new ArrayList<>(c.check.violations);
        all.addAll(exactlyOnce(c));
        all.addAll(converged(c));
        return all;
    }

    static void sweep(String label, Set<Bug> bugs, long from, long to) {
        int failed = 0;
        String first = "";
        for (long seed = from; seed <= to; seed++) {
            List<String> v = verdict(chaos(seed, bugs));
            if (!v.isEmpty()) { failed++; if (first.isEmpty()) first = "first: seed " + seed + ", " + v.get(0); }
        }
        System.out.println(String.format("%-20s %5d of %d seeds fail  %s", label, failed, to - from + 1, first));
    }

    public static void main(String[] args) {
        String mode = args.length > 0 ? args[0] : "";
        if (mode.equals("stats")) {
            long sent = 0, lost = 0, dup = 0, el = 0, sd = 0, rep = 0, red = 0, ret = 0, acked = 0;
            for (long seed = 1; seed <= 200; seed++) {
                Cluster c = chaos(seed);
                sent += c.world.sent; lost += c.world.lost; dup += c.world.duplicated;
                el += c.elections; sd += c.stepDowns; rep += c.repairs; red += c.redirects; ret += c.retries;
                acked += c.clients.stream().mapToInt(cl -> cl.results.size()).sum();
            }
            System.out.println("200 chaos seeds: " + sent + " messages sent, " + lost + " lost, " + dup + " duplicated; " + el
                + " elections, " + sd + " step-downs, " + rep + " log repairs; " + acked
                + " client commands acknowledged after " + red + " redirects and " + ret + " timeouts");
            return;
        }
        System.out.println("== 300 chaos seeds each: 10% loss, 10% duplication, 2-30 ms delays, crashes, partitions");
        sweep("correct", Set.of(), 1, 300);
        for (Bug bug : Bug.values()) sweep(bug.name(), Set.of(bug), 1, 300);
        if (mode.equals("long")) for (Bug bug : List.of(Bug.FORGET_VOTE, Bug.OLD_TERM_COMMIT)) sweep(bug.name(), Set.of(bug), 1, 5000);
    }
}
