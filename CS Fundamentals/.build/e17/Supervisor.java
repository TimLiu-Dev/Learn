import java.io.*;
import java.util.*;

// A reconciliation loop: compare desired state with the processes actually running, then act.
public class Supervisor {
    record Desired(int replicas, String version) {}

    // Any process can be a replica. These are shell one-liners: warm up, say READY, then idle (60 s at most).
    static List<String> command(String version) {
        return version.equals("bad")
            ? List.of("sh", "-c", "sleep 0.2; exit 1")                    // crashes before it is ever ready
            : List.of("sh", "-c", "sleep 0.3; echo READY; exec sleep 60");
    }

    static class Replica {
        final int id; final String version; final Process process;
        volatile boolean ready = false;
        boolean announced = false, stopping = false;

        Replica(int id, String version) throws IOException {
            this.id = id; this.version = version;
            process = new ProcessBuilder(command(version)).redirectErrorStream(true).start();
            Thread t = new Thread(() -> process.inputReader().lines().forEach(line -> { if (line.equals("READY")) ready = true; }));
            t.setDaemon(true);
            t.start();
        }
    }

    volatile Desired desired = new Desired(0, "v1");
    final List<Replica> replicas = new ArrayList<>();
    private int nextId = 1, failures = 0;
    private long notBefore = 0;
    private final long t0 = System.nanoTime();
    private long now() { return (System.nanoTime() - t0) / 1_000_000; }
    void log(String msg) { System.out.printf("%5.1fs  %s%n", now() / 1000.0, msg); }

    synchronized void reconcileOnce() throws IOException {
        Desired want = desired;
        // 1. Observe: who died, who became ready?
        for (Replica r : List.copyOf(replicas)) {
            if (r.process.isAlive()) continue;
            replicas.remove(r);
            if (r.stopping) { log("r" + r.id + " " + r.version + " stopped"); continue; }
            failures++;
            long delay = Math.min(500L << (failures - 1), 4000L);         // exponential backoff, capped
            notBefore = now() + delay;
            log("r" + r.id + " " + r.version + " exited with code " + r.process.exitValue() + "; next start in " + delay + " ms");
        }
        for (Replica r : replicas) {
            if (r.ready && !r.announced) { r.announced = true; failures = 0; log("r" + r.id + " " + r.version + " ready"); }
        }

        // 2. Act, one step per tick. Rolling update: at most 1 extra replica, never fewer ready than desired.
        List<Replica> current = replicas.stream().filter(r -> r.version.equals(want.version()) && !r.stopping).toList();
        List<Replica> old = replicas.stream().filter(r -> !r.version.equals(want.version()) && !r.stopping).toList();
        long readyNew = current.stream().filter(r -> r.ready).count();
        long readyOld = old.stream().filter(r -> r.ready).count();
        boolean canStart = now() >= notBefore;
        Comparator<Replica> notReadyFirst = Comparator.comparingInt(r -> r.ready ? 1 : 0);
        if (old.isEmpty()) {                                               // plain scaling
            if (current.size() < want.replicas() && canStart) start(want.version());
            else if (current.size() > want.replicas()) stop(Collections.min(current, notReadyFirst));
            return;
        }
        Replica victim = Collections.min(old, notReadyFirst);              // a not-ready old one goes first
        if (readyNew >= want.replicas()) stop(victim);                     // new ones carry the load: retire the old
        else if (readyOld + readyNew - (victim.ready ? 1 : 0) >= want.replicas()) stop(victim);
        else if (current.size() + old.size() <= want.replicas() && current.stream().allMatch(r -> r.ready) && canStart)
            start(want.version());
    }

    private void start(String version) throws IOException {
        Replica r = new Replica(nextId++, version);
        replicas.add(r);
        log("start r" + r.id + " " + version);
    }

    private void stop(Replica r) {
        r.stopping = true;
        r.process.destroy();                                               // SIGTERM
        log("stop r" + r.id + " " + r.version);
    }

    synchronized long pidOf(int id) {
        return replicas.stream().filter(r -> r.id == id).findFirst().orElseThrow().process.pid();
    }

    void want(int replicas, String version, long thenWaitMs) throws InterruptedException {
        desired = new Desired(replicas, version);
        log("desired: " + replicas + " x " + version);
        Thread.sleep(thenWaitMs);
    }

    public static void main(String[] args) throws Exception {
        Supervisor sup = new Supervisor();
        Thread loop = new Thread(() -> {
            try {
                while (!Thread.currentThread().isInterrupted()) { sup.reconcileOnce(); Thread.sleep(100); }
            } catch (InterruptedException e) { /* asked to stop */ }
            catch (IOException e) { throw new UncheckedIOException(e); }
        });
        loop.start();
        sup.want(3, "v1", 1500);
        new ProcessBuilder("kill", "-9", String.valueOf(sup.pidOf(2))).start().waitFor();
        sup.log("kill -9 r2");
        Thread.sleep(1500);
        sup.want(5, "v1", 1500);
        sup.want(2, "v1", 1000);
        sup.want(2, "v2", 2500);
        sup.want(2, "bad", 5000);
        sup.want(0, "bad", 1000);
        loop.interrupt(); loop.join();
        sup.replicas.forEach(r -> r.process.destroyForcibly());           // leave nothing behind
    }
}
