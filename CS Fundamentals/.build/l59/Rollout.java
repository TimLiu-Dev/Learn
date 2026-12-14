import com.sun.net.httpserver.HttpServer;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.Executors;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

public class Rollout {
    static final long BEGAN = System.nanoTime();
    static double secs() { return (System.nanoTime() - BEGAN) / 1e9; }
    static void event(String msg) { System.out.println("%5.1f s  %s".formatted(secs(), msg)); }

    record Reply(int status, String body) { }

    static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(1)).build();
    static Reply call(String method, URI uri) {
        try {
            HttpRequest req = HttpRequest.newBuilder(uri).timeout(Duration.ofSeconds(5)).method(method, HttpRequest.BodyPublishers.noBody()).build();
            HttpResponse<String> r = HTTP.send(req, HttpResponse.BodyHandlers.ofString());
            return new Reply(r.statusCode(), r.body());
        } catch (IOException | InterruptedException e) {
            return new Reply(-1, e.toString());
        }
    }

    static void sleep(long ms) {
        try { Thread.sleep(ms); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
    }

    /** One running server process. */
    static final class Instance {
        final String name, release; final Process process; final URI uri;
        volatile boolean inRotation = false;
        Instance(String name, String release, Process process, URI uri) {
            this.name = name; this.release = release; this.process = process; this.uri = uri;
        }
    }

    /** A round-robin load balancer that only uses instances whose /ready says 200 (L42 + Part 3). */
    static final class Balancer implements AutoCloseable {
        final List<Instance> instances = new CopyOnWriteArrayList<>();
        private final AtomicInteger next = new AtomicInteger();
        private final AtomicBoolean running = new AtomicBoolean(true);
        private final HttpServer server;

        Balancer() throws IOException {
            server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 200);
            server.setExecutor(Executors.newVirtualThreadPerTaskExecutor());
            server.createContext("/", ex -> {
                List<Instance> up = instances.stream().filter(i -> i.inRotation).toList();
                Reply r = up.isEmpty() ? new Reply(503, "no instance ready")
                    : call(ex.getRequestMethod(), up.get(Math.floorMod(next.getAndIncrement(), up.size())).uri.resolve(ex.getRequestURI()));
                byte[] bytes = r.body().getBytes();
                ex.sendResponseHeaders(r.status() < 0 ? 502 : r.status(), bytes.length);
                try (OutputStream out = ex.getResponseBody()) { out.write(bytes); }
            });
            server.start();
            Thread.ofPlatform().daemon().start(() -> {
                while (running.get()) {
                    for (Instance i : instances) i.inRotation = call("GET", i.uri.resolve("/ready")).status() == 200;
                    sleep(200);
                }
            });
        }

        URI uri() { return URI.create("http://127.0.0.1:" + server.getAddress().getPort()); }

        @Override public void close() { running.set(false); server.stop(0); }
    }

    /** Four clients that sign members up and read members back, nonstop, through the balancer. */
    static final class Load {
        final AtomicInteger requests = new AtomicInteger(), failed = new AtomicInteger(), wrong = new AtomicInteger();
        final List<String> firstErrors = new CopyOnWriteArrayList<>();
        private final ConcurrentHashMap<Long, String> expected = new ConcurrentHashMap<>();
        private final AtomicBoolean running = new AtomicBoolean(true);
        private final AtomicInteger counter = new AtomicInteger();
        private final URI base;
        private final List<Thread> clients = new ArrayList<>();

        Load(URI base) {
            this.base = base;
            for (int i = 0; i < 4; i++) clients.add(Thread.ofVirtual().start(this::loop));
        }

        private void loop() {
            while (running.get()) {
                int n = counter.incrementAndGet();
                Reply post = call("POST", base.resolve("/members?name=Member%20" + n + "&email=m" + n + "@example.com"));
                count(post.status() == 201, post);
                if (post.status() == 201) expected.put(Long.parseLong(post.body()), "Member " + n);
                List<Long> ids = new ArrayList<>(expected.keySet());
                if (ids.isEmpty()) continue;
                long pick = ids.get(ThreadLocalRandom.current().nextInt(ids.size()));
                Reply get = call("GET", base.resolve("/members/" + pick));
                count(get.status() == 200, get);
                if (get.status() == 200 && !get.body().equals(expected.get(pick))) wrong.incrementAndGet();
            }
        }

        private void count(boolean ok, Reply r) {
            requests.incrementAndGet();
            if (!ok) {
                failed.incrementAndGet();
                if (firstErrors.size() < 2) firstErrors.add(r.status() + " " + r.body().substring(0, Math.min(90, r.body().length())));
            }
        }

        void stop() throws InterruptedException { running.set(false); for (Thread t : clients) t.join(); }
    }

    /**
     * Watches the load's error rate like an SLO alert (99.9%, page at burn rate 14.4), but with the
     * windows shrunk to fit a 15-second incident: 3 s long and 0.25 s short (1/12, as the workbook suggests).
     */
    static final class Monitor {
        record Sample(double time, int requests, int failed) { }
        private final List<Sample> samples = new CopyOnWriteArrayList<>();
        volatile boolean firing = false;
        private final AtomicBoolean running = new AtomicBoolean(true);
        private final Load load;
        private final Thread thread;

        Monitor(Load load) {
            this.load = load;
            thread = Thread.ofPlatform().daemon().start(this::watch);
        }

        private void watch() {
            double lastStatus = secs();
            while (running.get()) {
                double now = secs();
                samples.add(new Sample(now, load.requests.get(), load.failed.get()));
                double lng = errorRate(3.0), shrt = errorRate(0.25);
                // No requests in a window means no evidence either way: keep the current state.
                boolean on = Double.isNaN(lng) || Double.isNaN(shrt) ? firing : lng > 14.4 * 0.001 && shrt > 14.4 * 0.001;
                if (on != firing) {
                    firing = on;
                    if (on) event("ALERT PAGE: burn rate %.0f over 3 s, %.0f over 0.25 s".formatted(lng / 0.001, shrt / 0.001));
                    else event("alert resolves");
                }
                if (now - lastStatus >= 1.0) {
                    lastStatus = now;
                    int[] r = requestsIn(1.0);
                    System.out.println("%5.1f s      status: %d requests in the last second, %.0f%% failed"
                        .formatted(now, r[0], 100.0 * r[1] / Math.max(1, r[0])));
                }
                sleep(50);
            }
        }

        private int[] requestsIn(double window) {
            Sample last = samples.getLast();
            Sample first = samples.stream().filter(s -> s.time() >= last.time() - window).findFirst().orElse(last);
            return new int[] {last.requests() - first.requests(), last.failed() - first.failed()};
        }

        private double errorRate(double window) {
            int[] r = requestsIn(window);
            return r[0] == 0 ? Double.NaN : (double) r[1] / r[0];
        }

        void stop() throws InterruptedException { running.set(false); thread.join(); }
    }

    static final class Fleet {
        private final Path dbFile;
        final Balancer lb;
        private final AtomicInteger ids = new AtomicInteger();

        Fleet(Path dbFile, Balancer lb) {
            this.dbFile = dbFile;
            this.lb = lb;
            // if the script itself crashes, don't leave servers running
            Runtime.getRuntime().addShutdownHook(new Thread(() -> lb.instances.forEach(i -> i.process.destroy())));
        }

        Instance start(String release) throws IOException {
            String java = ProcessHandle.current().info().command().orElseThrow();
            Process p = new ProcessBuilder(java, "--enable-native-access=ALL-UNNAMED", "-cp", System.getProperty("java.class.path"),
                "Members.java", dbFile.toString(), release).redirectErrorStream(true).start();
            BufferedReader out = p.inputReader();
            String port = out.readLine().replace("PORT ", "");
            Thread.ofPlatform().daemon().start(() -> out.lines().forEach(l -> { }));   // keep its pipe empty
            Instance i = new Instance(release + "#" + ids.incrementAndGet(), release, p, URI.create("http://127.0.0.1:" + port));
            lb.instances.add(i);
            while (!i.inRotation) sleep(20);              // the balancer has seen /ready answer 200
            return i;
        }

        void stop(Instance i) throws IOException, InterruptedException {
            new ProcessBuilder("kill", "-TERM", String.valueOf(i.process.pid())).start().waitFor();
            i.process.waitFor();                          // readiness off, drained, exited
            lb.instances.remove(i);
        }

        /** Replace every instance of one release with the next, one at a time. */
        void roll(String from, String to, long bake) throws IOException, InterruptedException {
            for (Instance old : lb.instances.stream().filter(i -> i.release.equals(from)).toList()) {
                Instance fresh = start(to);
                event("  " + fresh.name + " in rotation");
                sleep(bake);
                stop(old);
                event("  " + old.name + " drained and stopped");
            }
        }
    }

    static List<Migrator.Migration> upTo(int version) throws IOException {
        return Migrator.load(Path.of("db")).stream().filter(m -> m.version() <= version).toList();
    }

    static void migrate(Path dbFile, List<Migrator.Migration> migrations) throws Exception {
        try (Connection c = DriverManager.getConnection("jdbc:sqlite:" + dbFile + "?busy_timeout=5000")) {
            for (Migrator.Migration m : Migrator.migrate(c, migrations)) event("  applied V" + m.version() + " " + m.description());
        }
    }

    interface Step { void run() throws Exception; }

    static int[] mark = {0, 0, 0};

    static void step(Load load, String name, Step action) throws Exception {
        event(name);
        action.run();
        int[] now = {load.requests.get(), load.failed.get(), load.wrong.get()};
        System.out.println("        -> %d requests, %d failed, %d wrong reads".formatted(now[0] - mark[0], now[1] - mark[1], now[2] - mark[2]));
        mark = now;
    }

    public static void main(String[] args) throws Exception {
        boolean bad = args.length > 0 && args[0].equals("bad");
        Path dbFile = Files.createTempFile("members", ".db");
        migrate(dbFile, upTo(3));
        try (Balancer lb = new Balancer()) {
            Fleet fleet = new Fleet(dbFile, lb);
            for (int i = 0; i < 2; i++) fleet.start("v1");
            Load load = new Load(lb.uri());
            if (!bad) {
                step(load, "0. two v1 instances serving", () -> sleep(1000));
                step(load, "1. expand", () -> migrate(dbFile, upTo(4)));
                step(load, "2. roll out v2 (writes both columns)", () -> fleet.roll("v1", "v2", 0));
                step(load, "3. backfill full_name, 50 rows per transaction", () -> {
                    try (Connection c = DriverManager.getConnection("jdbc:sqlite:" + dbFile + "?busy_timeout=5000")) {
                        int batches = 0, rows = 0;
                        while (true) {
                            int n;
                            try (PreparedStatement ps = c.prepareStatement("UPDATE members SET full_name = name WHERE id IN "
                                    + "(SELECT id FROM members WHERE full_name IS NULL LIMIT 50)")) {
                                n = ps.executeUpdate();
                            }
                            if (n == 0) break;
                            batches++; rows += n; sleep(20);      // leave room for live traffic between batches
                        }
                        event("  " + rows + " rows in " + batches + " batches");
                    }
                });
                step(load, "4. roll out v3 (full_name only)", () -> fleet.roll("v2", "v3", 0));
                step(load, "5. contract", () -> migrate(dbFile, upTo(5)));
                step(load, "6. v3 serving on the final schema", () -> sleep(1000));
            } else {
                sleep(1000);                                  // let the clients warm up
                Monitor monitor = new Monitor(load);
                sleep(2000);
                event("DEPLOY #42 starts: migration V4 renames name to full_name, then v3 rolls out one instance at a time");
                List<Migrator.Migration> all = new ArrayList<>(upTo(3));
                all.addAll(Migrator.load(Path.of("bad")));
                migrate(dbFile, all);
                Instance canary = fleet.start("v3");
                event("  " + canary.name + " in rotation; pipeline bakes it for 3 s before the next instance");
                while (!monitor.firing) sleep(20);
                sleep(1000);
                event("on-call acknowledges the page and declares an incident; deploy #42 paused");
                event("MITIGATION 1: roll back, remove " + canary.name);
                fleet.stop(canary);
                event("  " + canary.name + " stopped; only v1 left");
                sleep(2000);
                event("errors went UP: v1 can't find column name, and the rollback didn't undo the migration");
                event("MITIGATION 2: roll forward, replace every v1 with v3");
                fleet.roll("v1", "v3", 0);
                while (monitor.firing) sleep(20);
                sleep(2000);
                event("incident over: v3 serving, error rate back to 0%");
                monitor.stop();
            }
            load.stop();
            System.out.println("TOTAL: " + load.requests.get() + " requests, " + load.failed.get() + " failed, " + load.wrong.get() + " wrong reads");
            for (String e : load.firstErrors) System.out.println("first errors: " + e);
            for (Instance i : List.copyOf(lb.instances)) fleet.stop(i);
        }
    }
}
