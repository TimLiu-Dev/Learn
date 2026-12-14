// A mini orchestrator. Three roles in one file (compile first: javac -d out Orch.java):
//   java -cp out Orch run desired.properties   control loop + round-robin proxy
//   java -cp out Orch replica v1               one replica of a tiny HTTP service (the loop starts these)
//   java -cp out Orch load URL SECONDS         a load script that counts failed requests
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.*;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.*;
import java.nio.file.*;
import java.time.Duration;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.*;
import java.util.stream.*;

public class Orch {
    static final HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofMillis(300)).build();

    static HttpResponse<String> get(String url, long timeoutMs) throws IOException, InterruptedException {
        return client.send(HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofMillis(timeoutMs)).build(),
            HttpResponse.BodyHandlers.ofString());
    }

    static void reply(HttpExchange ex, int code, String body) throws IOException {
        byte[] bytes = body.getBytes();
        ex.sendResponseHeaders(code, bytes.length);
        try (OutputStream out = ex.getResponseBody()) { out.write(bytes); }
    }

    // ---------------- replica ----------------
    static void replica(String version) throws Exception {
        long bornAt = System.nanoTime();
        AtomicBoolean stopping = new AtomicBoolean(false);
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.setExecutor(Executors.newVirtualThreadPerTaskExecutor());
        server.createContext("/", ex -> {
            try { Thread.sleep(5); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }   // 5 ms of "work"
            reply(ex, 200, "hello from " + version + "\n");
        });
        server.createContext("/ready", ex -> {
            boolean warm = System.nanoTime() - bornAt > 500_000_000L;               // 0.5 s warm-up
            if (warm && !stopping.get()) reply(ex, 200, "ready\n"); else reply(ex, 503, "not ready\n");
        });
        Runtime.getRuntime().addShutdownHook(new Thread(() -> { stopping.set(true); server.stop(1); }));  // SIGTERM: finish in-flight work
        server.start();
        System.out.println("PORT " + server.getAddress().getPort());
        ProcessHandle.current().parent().ifPresent(p -> p.onExit().thenRun(() -> Runtime.getRuntime().halt(0)));  // orphaned: stop
        Thread.sleep(300_000);                                                          // and never outlive 5 minutes
        System.exit(0);
    }

    // ---------------- orchestrator ----------------
    static class Rep {
        final int id; final String version; final Process process;
        volatile int port = 0;
        boolean ready = false, announced = false, stopping = false;
        long drainingSince = -1;

        Rep(int id, String version, Process process) {
            this.id = id; this.version = version; this.process = process;
            Thread t = new Thread(() -> process.inputReader().lines()
                .forEach(line -> { if (line.startsWith("PORT ")) port = Integer.parseInt(line.substring(5)); }));
            t.setDaemon(true);
            t.start();
        }
        boolean active() { return drainingSince < 0 && !stopping; }
    }

    static class Orchestrator {
        private final Path desiredFile;
        private final List<Rep> reps = new CopyOnWriteArrayList<>();
        volatile List<Rep> pool = List.of();                     // what the proxy may route to
        private int nextId = 1, failures = 0;
        private long notBefore = 0;
        private final long t0 = System.nanoTime();

        Orchestrator(Path desiredFile) { this.desiredFile = desiredFile; }
        long now() { return (System.nanoTime() - t0) / 1_000_000; }
        void log(String msg) { System.out.printf("%5.1fs  %s%n", now() / 1000.0, msg); }

        record Desired(int replicas, String version) {}

        Desired desired() throws IOException {
            Properties p = new Properties();
            try (Reader r = Files.newBufferedReader(desiredFile)) { p.load(r); }
            return new Desired(Integer.parseInt(p.getProperty("replicas").trim()), p.getProperty("version").trim());
        }

        boolean probe(Rep r) {
            if (r.port == 0) return false;
            try { return get("http://127.0.0.1:" + r.port + "/ready", 200).statusCode() == 200; }
            catch (IOException | InterruptedException e) { return false; }
        }

        /** One pass of the control loop. Returns false once everything is stopped and nothing is wanted. */
        boolean tick() throws IOException {
            Desired want = desired();
            // 1. Observe.
            for (Rep r : reps) {
                if (r.process.isAlive()) continue;
                reps.remove(r);
                if (r.stopping) { log("r" + r.id + " " + r.version + " exited"); continue; }
                failures++;
                long delay = Math.min(500L << (failures - 1), 4000L);
                notBefore = now() + delay;
                log("r" + r.id + " " + r.version + " died (exit " + r.process.exitValue() + "); next start in " + delay + " ms");
            }
            for (Rep r : reps) if (!r.stopping) r.ready = probe(r);
            for (Rep r : reps) if (r.ready && !r.announced) {
                r.announced = true; failures = 0;
                log("r" + r.id + " " + r.version + " ready on port " + r.port);
            }
            for (Rep r : reps) if (r.drainingSince >= 0 && !r.stopping && now() - r.drainingSince >= 300) {
                r.stopping = true; r.process.destroy(); log("SIGTERM r" + r.id);   // drained for 0.3 s: stop it
            }
            List<Rep> newPool = reps.stream().filter(r -> r.ready && r.active()).toList();
            if (!ids(newPool).equals(ids(pool)))
                log("pool " + newPool.stream().map(r -> "r" + r.id + " " + r.version).toList());
            pool = newPool;
            if (want.replicas() == 0 && reps.isEmpty()) return false;

            // 2. Act: the Supervisor's rules, but "stop" means drain first.
            List<Rep> current = reps.stream().filter(r -> r.active() && r.version.equals(want.version())).toList();
            List<Rep> old = reps.stream().filter(r -> r.active() && !r.version.equals(want.version())).toList();
            long readyNew = current.stream().filter(r -> r.ready).count();
            long readyOld = old.stream().filter(r -> r.ready).count();
            Comparator<Rep> notReadyFirst = Comparator.comparingInt(r -> r.ready ? 1 : 0);
            if (old.isEmpty()) {
                if (current.size() < want.replicas() && now() >= notBefore) start(want.version());
                else if (current.size() > want.replicas()) drain(Collections.min(current, notReadyFirst));
                return true;
            }
            Rep victim = Collections.min(old, notReadyFirst);
            if (readyNew >= want.replicas()) drain(victim);
            else if (readyOld + readyNew - (victim.ready ? 1 : 0) >= want.replicas()) drain(victim);
            else if (current.size() + old.size() <= want.replicas() && current.stream().allMatch(r -> r.ready)
                     && now() >= notBefore) start(want.version());
            return true;
        }

        static List<Integer> ids(List<Rep> reps) { return reps.stream().map(r -> r.id).toList(); }

        void start(String version) throws IOException {
            List<String> cmd = List.of(ProcessHandle.current().info().command().orElseThrow(),
                "-cp", System.getProperty("java.class.path"), "Orch", "replica", version);
            Rep r = new Rep(nextId++, version, new ProcessBuilder(cmd).redirectErrorStream(true).start());
            reps.add(r);
            log("start r" + r.id + " " + version + " (pid " + r.process.pid() + ")");
        }

        void drain(Rep r) {
            r.drainingSince = now();
            pool = pool.stream().filter(x -> x != r).toList();      // no new requests from now on
            log("drain r" + r.id + " " + r.version);
        }

        void stopAll() { reps.forEach(r -> r.process.destroyForcibly()); }
    }

    static void run(Path desiredFile, int proxyPort) throws Exception {
        Orchestrator orch = new Orchestrator(desiredFile);
        AtomicInteger rr = new AtomicInteger(), retried = new AtomicInteger();
        HttpServer proxy = HttpServer.create(new InetSocketAddress("127.0.0.1", proxyPort), 0);
        proxy.setExecutor(Executors.newVirtualThreadPerTaskExecutor());
        proxy.createContext("/", ex -> {
            List<Rep> backends = orch.pool;
            HttpResponse<String> answer = null;
            for (int attempt = 1; attempt <= 3 && !backends.isEmpty(); attempt++) {   // GET is idempotent: retry is safe
                Rep r = backends.get(Math.floorMod(rr.getAndIncrement(), backends.size()));
                try { answer = get("http://127.0.0.1:" + r.port + ex.getRequestURI(), 1000); break; }
                catch (IOException e) { retried.incrementAndGet(); }
                catch (InterruptedException e) { Thread.currentThread().interrupt(); break; }
            }
            if (answer == null) reply(ex, 502, "no healthy replica\n"); else reply(ex, answer.statusCode(), answer.body());
        });
        proxy.start();
        orch.log("proxy on http://127.0.0.1:" + proxyPort + "/");
        long deadline = System.nanoTime() + 300_000_000_000L;      // stop by itself after 5 minutes at most
        try {
            while (orch.tick() && System.nanoTime() < deadline) Thread.sleep(100);
        } finally {
            proxy.stop(0);
            orch.stopAll();
            orch.log("orchestrator stopped; proxy retried " + retried.get() + " request(s)");
        }
    }

    // ---------------- load script ----------------
    static void load(String url, int seconds) throws Exception {
        AtomicInteger failed = new AtomicInteger();
        Map<String, AtomicInteger> byVersion = new ConcurrentHashMap<>();
        long end = System.nanoTime() + seconds * 1_000_000_000L;
        List<Thread> workers = new ArrayList<>();
        for (int i = 0; i < 4; i++) workers.add(Thread.ofPlatform().start(() -> {
            while (System.nanoTime() < end) {
                try {
                    HttpResponse<String> r = get(url, 2000);
                    if (r.statusCode() == 200) {
                        String body = r.body().trim();
                        byVersion.computeIfAbsent(body.substring(body.lastIndexOf(' ') + 1), k -> new AtomicInteger()).incrementAndGet();
                    } else failed.incrementAndGet();
                } catch (Exception e) { failed.incrementAndGet(); }
            }
        }));
        for (int s = 1; s <= seconds; s++) {
            Thread.sleep(1000);
            Map<String, Integer> snapshot = new TreeMap<>();
            byVersion.forEach((v, n) -> snapshot.put(v, n.get()));
            int ok = snapshot.values().stream().mapToInt(Integer::intValue).sum();
            System.out.printf("t=%2ds  ok %5d  failed %d  %s%n", s, ok, failed.get(), snapshot);
        }
        for (Thread w : workers) w.join();
        int ok = byVersion.values().stream().mapToInt(AtomicInteger::get).sum();
        System.out.println("total: " + (ok + failed.get()) + " requests, " + failed.get() + " failed");
    }

    public static void main(String[] args) throws Exception {
        switch (args.length > 0 ? args[0] : "") {
            case "replica" -> replica(args[1]);
            case "run" -> run(Path.of(args[1]), args.length > 2 ? Integer.parseInt(args[2]) : 18080);
            case "load" -> load(args[1], Integer.parseInt(args[2]));
            default -> { System.err.println("usage: run FILE [PORT] | replica VERSION | load URL SECONDS"); System.exit(2); }
        }
    }
}
