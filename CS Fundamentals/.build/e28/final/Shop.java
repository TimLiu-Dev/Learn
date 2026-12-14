import com.sun.net.httpserver.HttpServer;
import java.io.BufferedWriter;
import java.net.*;
import java.net.http.*;
import java.nio.file.*;
import java.security.SecureRandom;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Function;
import java.util.regex.*;
import java.util.stream.Collectors;

// E28 final: two services with traceparent propagation, a JSON-lines span exporter,
// then a histogram-based latency report and an SLO burn-rate alert evaluated over the spans.
//   java Shop.java run spans.jsonl      (serve 3,000 checkouts, export every span)
//   java Shop.java report spans.jsonl   (p50/p90/p99 per span name, then the alert)
public class Shop {
    record Ctx(String traceId, String spanId, boolean sampled) {
        String header() { return "00-" + traceId + "-" + spanId + "-" + (sampled ? "01" : "00"); }
    }

    static final Pattern TP = Pattern.compile("00-([0-9a-f]{32})-([0-9a-f]{16})-([0-9a-f]{2})");

    static Ctx parseTraceparent(String h) {
        if (h == null) return null;
        Matcher m = TP.matcher(h);
        if (!m.matches() || m.group(1).matches("0+") || m.group(2).matches("0+")) return null;
        return new Ctx(m.group(1), m.group(2), (Integer.parseInt(m.group(3), 16) & 1) == 1);
    }

    // ---------- exporter: spans go to a queue; one thread writes them as JSON lines ----------
    static class JsonlExporter implements AutoCloseable {
        private final BlockingQueue<String> queue = new LinkedBlockingQueue<>();
        private final Thread writer;

        JsonlExporter(Path path) throws Exception {
            BufferedWriter out = Files.newBufferedWriter(path);
            writer = Thread.ofPlatform().start(() -> {
                try (out) {
                    for (String line = queue.take(); !line.equals("EOF"); line = queue.take()) { out.write(line); out.newLine(); }
                } catch (Exception e) { throw new RuntimeException(e); }
            });
        }

        void export(String service, String name, String kind, Ctx ctx, String parent, long startNs, long endNs, int status) {
            queue.add("{\"service\":\"" + service + "\",\"name\":\"" + name + "\",\"kind\":\"" + kind + "\",\"trace_id\":\"" + ctx.traceId()
                    + "\",\"span_id\":\"" + ctx.spanId() + "\",\"parent_span_id\":" + (parent == null ? "null" : "\"" + parent + "\"")
                    + ",\"start_ns\":" + startNs + ",\"end_ns\":" + endNs + ",\"http.response.status_code\":" + status
                    + ",\"status\":\"" + (status >= 500 ? "ERROR" : "UNSET") + "\"}");
        }

        @Override public void close() throws InterruptedException { queue.add("EOF"); writer.join(); }
    }

    static final SecureRandom ids = new SecureRandom();
    static String hex(int n) { byte[] b = new byte[n]; ids.nextBytes(b); return HexFormat.of().formatHex(b); }

    static HttpServer server(JsonlExporter exporter, String service, String path, Function<Ctx, Integer> handle) throws Exception {
        HttpServer s = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        s.setExecutor(Executors.newVirtualThreadPerTaskExecutor());
        s.createContext(path, ex -> {
            Ctx parent = parseTraceparent(ex.getRequestHeaders().getFirst("traceparent"));
            Ctx ctx = new Ctx(parent != null ? parent.traceId() : hex(16), hex(8), parent == null || parent.sampled());
            long start = System.nanoTime();
            int status = handle.apply(ctx);
            ex.sendResponseHeaders(status, -1);
            ex.close();
            exporter.export(service, "GET " + path, "SERVER", ctx, parent == null ? null : parent.spanId(), start, System.nanoTime(), status);
        });
        s.start();
        return s;
    }

    static void run(Path file) throws Exception {
        JsonlExporter exporter = new JsonlExporter(file);
        HttpClient client = HttpClient.newBuilder().executor(Executors.newVirtualThreadPerTaskExecutor()).build();
        AtomicInteger served = new AtomicInteger();
        Random chaos = new Random(28);

        // pricing: usually fast; requests 1,200-1,799 hit an "incident": slow and sometimes failing
        HttpServer pricing = server(exporter, "pricing", "/price", ctx -> {
            int n = served.incrementAndGet();
            boolean incident = n >= 1200 && n <= 1799, slow, fail;
            synchronized (chaos) {
                slow = chaos.nextDouble() < (incident ? 0.15 : 0.002);
                fail = chaos.nextDouble() < (incident ? 0.05 : 0.001);
            }
            try { Thread.sleep(slow ? 300 : 5 + n % 10); } catch (InterruptedException e) { throw new RuntimeException(e); }
            return fail ? 500 : 200;
        });
        URI priceUrl = URI.create("http://127.0.0.1:" + pricing.getAddress().getPort() + "/price");

        // shop: calls pricing with a client span whose id travels in traceparent
        HttpServer shop = server(exporter, "shop", "/checkout", ctx -> {
            Ctx call = new Ctx(ctx.traceId(), hex(8), ctx.sampled());
            long start = System.nanoTime();
            int status;
            try {
                status = client.send(HttpRequest.newBuilder(priceUrl).header("traceparent", call.header()).build(),
                        HttpResponse.BodyHandlers.discarding()).statusCode();
            } catch (Exception e) { status = 599; }
            exporter.export("shop", "call pricing", "CLIENT", call, ctx.spanId(), start, System.nanoTime(), status);
            return status >= 500 ? 502 : 200;
        });
        URI shopUrl = URI.create("http://127.0.0.1:" + shop.getAddress().getPort() + "/checkout");

        long t0 = System.nanoTime();
        try (ExecutorService pool = Executors.newFixedThreadPool(16)) {    // 16 users clicking "checkout" in a loop
            for (int i = 0; i < 3000; i++)
                pool.submit(() -> client.send(HttpRequest.newBuilder(shopUrl).build(), HttpResponse.BodyHandlers.discarding()));
        }
        shop.stop(0); pricing.stop(0); exporter.close();
        try (var lines = Files.lines(file)) {
            System.out.printf("served 3000 checkouts in %.1f s; %d spans in %s%n", (System.nanoTime() - t0) / 1e9, lines.count(), file);
        }
    }

    // ---------- report: log-linear histograms over the exported spans ----------
    static class Histo {                                                 // 32 sub-buckets: a bucket is <= 1/32 wide
        final int bits = 5, sub = 1 << bits;
        final long[] counts = new long[64 * sub];
        long total;
        int index(long v) {
            if (v < sub) return (int) v;
            int shift = (63 - Long.numberOfLeadingZeros(v)) - bits;
            return sub + shift * sub + (int) ((v >> shift) - sub);
        }
        long lower(int i) { return i < sub ? i : (long) ((i - sub) % sub + sub) << ((i - sub) / sub); }
        void record(long v) { counts[index(v)]++; total++; }
        long percentile(double q) {
            long rank = (long) Math.ceil(q * total), seen = 0;
            for (int i = 0; i < counts.length; i++) { seen += counts[i]; if (seen >= rank) return lower(i); }
            throw new IllegalStateException("empty");
        }
    }

    record Span(String service, String name, long startNs, long micros, boolean error) { }

    static String field(String line, String key) {
        Matcher m = Pattern.compile("\"" + Pattern.quote(key) + "\":\"?([^\",}]*)").matcher(line);
        if (!m.find()) throw new IllegalArgumentException(key);
        return m.group(1);
    }

    static double burn(List<Span> w) { return w.stream().filter(s -> s.error() || s.micros() > 250_000).count() / (double) w.size() / 0.01; }

    static void report(Path file) throws Exception {
        List<Span> spans = Files.readAllLines(file).stream().map(l -> {
            long start = Long.parseLong(field(l, "start_ns"));
            return new Span(field(l, "service"), field(l, "name"), start, (Long.parseLong(field(l, "end_ns")) - start) / 1000,
                    field(l, "status").equals("ERROR"));
        }).toList();
        System.out.printf("%-24s %6s %8s %8s %8s %8s%n", "span", "count", "p50 ms", "p90 ms", "p99 ms", "errors");
        Map<String, List<Span>> groups = spans.stream().collect(Collectors.groupingBy(s -> s.service() + " " + s.name(), TreeMap::new, Collectors.toList()));
        groups.forEach((key, group) -> {
            Histo h = new Histo();
            group.forEach(s -> h.record(s.micros()));
            System.out.printf("%-24s %6d %8.1f %8.1f %8.1f %8d%n", key, h.total, h.percentile(0.5) / 1000.0,
                    h.percentile(0.9) / 1000.0, h.percentile(0.99) / 1000.0, group.stream().filter(Span::error).count());
        });

        // SLO: 99% of checkouts succeed in under 250 ms. Alert when the error budget burns fast
        // in both a short window (last 300 checkouts) and a long one (last 1,500), as in L59.
        List<Span> checkouts = spans.stream().filter(s -> s.service().equals("shop") && s.name().equals("GET /checkout"))
                .sorted(Comparator.comparingLong(Span::startNs)).toList();
        System.out.println();
        System.out.println("alert CheckoutBurn: burn(last 300) > 10 and burn(last 1500) > 2");
        boolean firing = false;
        for (int end = 300; end <= checkouts.size(); end += 300) {
            double shortBurn = burn(checkouts.subList(end - 300, end)), longBurn = burn(checkouts.subList(Math.max(0, end - 1500), end));
            boolean now = shortBurn > 10 && longBurn > 2;
            Histo h = new Histo();
            checkouts.subList(end - 300, end).forEach(s -> h.record(s.micros()));
            String change = now != firing ? (now ? "  <- FIRING" : "  <- resolved") : "";
            System.out.printf("checkouts %4d-%4d  p99 %6.1f ms  burn short %5.1f  long %5.1f%s%n", end - 299, end,
                    h.percentile(0.99) / 1000.0, shortBurn, longBurn, change);
            firing = now;
        }
    }

    public static void main(String[] args) throws Exception {
        Path file = Path.of(args.length > 1 ? args[1] : "spans.jsonl");
        switch (args.length == 0 ? "" : args[0]) {
            case "run" -> run(file);
            case "report" -> report(file);
            default -> System.out.println("usage: java Shop.java run|report [spans.jsonl]");
        }
    }
}
