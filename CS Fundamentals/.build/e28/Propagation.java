import com.sun.net.httpserver.HttpServer;
import java.io.OutputStream;
import java.net.*;
import java.net.http.*;
import java.security.SecureRandom;
import java.util.*;
import java.util.concurrent.*;
import java.util.function.Function;
import java.util.regex.Pattern;
import java.util.stream.*;

public class Propagation {
    // W3C traceparent: version-traceid-parentid-flags, e.g. 00-0af7651916cd43dd8448eb211c80319c-b7ad6b7169203331-01
    record TraceParent(String traceId, String parentId, boolean sampled) {
        static final Pattern HEX = Pattern.compile("[0-9a-f]+");

        String header() { return "00-" + traceId + "-" + parentId + "-" + (sampled ? "01" : "00"); }

        static TraceParent parse(String h) {
            if (h == null || h.length() < 55) return null;
            String version = h.substring(0, 2);
            if (!HEX.matcher(version).matches() || version.equals("ff") || h.charAt(2) != '-') return null;
            if (version.equals("00") && h.length() != 55) return null;           // version 00 has exactly 4 fields
            if (h.length() > 55 && h.charAt(55) != '-') return null;             // a later version may add fields after a dash
            String traceId = h.substring(3, 35), parentId = h.substring(36, 52), flags = h.substring(53, 55);
            if (h.charAt(35) != '-' || h.charAt(52) != '-') return null;
            if (!HEX.matcher(traceId).matches() || !HEX.matcher(parentId).matches() || !HEX.matcher(flags).matches()) return null;
            if (traceId.chars().allMatch(c -> c == '0') || parentId.chars().allMatch(c -> c == '0')) return null;
            return new TraceParent(traceId, parentId, (Integer.parseInt(flags, 16) & 1) == 1);
        }
    }

    record SpanRec(String service, String name, String traceId, String spanId, String parentId, long start, long end) { }

    static final Queue<SpanRec> collector = new ConcurrentLinkedQueue<>();   // stands in for the exporter + backend
    static final SecureRandom rng = new SecureRandom();
    static final HttpClient client = HttpClient.newHttpClient();
    static final ExecutorService threads = Executors.newVirtualThreadPerTaskExecutor();

    static String hex(int bytes) { byte[] b = new byte[bytes]; rng.nextBytes(b); return HexFormat.of().formatHex(b); }

    // Run a span: a child of `parent` if there is one, otherwise the root of a new trace
    static <T> T span(String service, String name, TraceParent parent, Function<TraceParent, T> block) {
        TraceParent ctx = new TraceParent(parent != null ? parent.traceId() : hex(16), hex(8), parent == null || parent.sampled());
        long start = System.nanoTime();
        try { return block.apply(ctx); } finally {
            collector.add(new SpanRec(service, name, ctx.traceId(), ctx.parentId(), parent == null ? null : parent.parentId(), start, System.nanoTime()));
        }
    }

    static HttpServer server(String service, Map<String, Function<TraceParent, String>> routes) throws Exception {
        HttpServer s = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        s.setExecutor(Executors.newVirtualThreadPerTaskExecutor());
        routes.forEach((path, handler) -> s.createContext(path, ex -> {
            TraceParent incoming = TraceParent.parse(ex.getRequestHeaders().getFirst("traceparent")); // invalid -> null -> new trace
            byte[] body = span(service, "GET " + path, incoming, handler).getBytes();
            ex.sendResponseHeaders(200, body.length);
            try (OutputStream out = ex.getResponseBody()) { out.write(body); }
        }));
        s.start();
        return s;
    }

    // A client span around one HTTP call, started on its own virtual thread; its id travels in the header
    static CompletableFuture<String> call(String service, String url, TraceParent ctx) {
        return CompletableFuture.supplyAsync(() -> span(service, "call " + url, ctx, child -> {
            try {
                return client.send(HttpRequest.newBuilder(URI.create(url)).header("traceparent", child.header()).build(),
                        HttpResponse.BodyHandlers.ofString()).body();
            } catch (Exception e) { throw new CompletionException(e); }
        }), threads);
    }

    static void sleep(long ms) { try { Thread.sleep(ms); } catch (InterruptedException e) { throw new RuntimeException(e); } }

    public static void main(String[] args) throws Exception {
        HttpServer pricing = server("pricing", Map.of(
                "/price", ctx -> { sleep(15); return "12.99"; },
                "/stock", ctx -> { sleep(60); return "3 left"; }));
        String p = "http://127.0.0.1:" + pricing.getAddress().getPort();
        HttpServer shop = server("shop", Map.of("/checkout", ctx -> {
            span("shop", "render cart", ctx, c -> { sleep(5); return null; });
            CompletableFuture<String> price = call("shop", p + "/price", ctx);   // both calls run in parallel
            CompletableFuture<String> stock = call("shop", p + "/stock", ctx);
            return price.join() + " / " + stock.join();
        }));
        URI url = URI.create("http://127.0.0.1:" + shop.getAddress().getPort() + "/checkout");

        Function<String, String> get = traceparent -> {
            HttpRequest.Builder b = HttpRequest.newBuilder(url);
            if (traceparent != null) b.header("traceparent", traceparent);
            try { return client.send(b.build(), HttpResponse.BodyHandlers.ofString()).body(); }
            catch (Exception e) { throw new RuntimeException(e); }
        };

        get.apply(null);                                                     // warm-up, not shown
        collector.clear();
        TraceParent caller = new TraceParent(hex(16), hex(8), true);
        System.out.println("client sends traceparent: " + caller.header());
        System.out.println("response: " + get.apply(caller.header()));
        Thread.sleep(50);                                                    // let the last spans land
        printTree(collector.stream().filter(s -> s.traceId().equals(caller.traceId())).toList(), caller.parentId());

        System.out.println();
        String h = caller.header();
        for (String bad : List.of(h.toUpperCase(), "ff" + h.substring(2), "00-" + "0".repeat(32) + h.substring(35))) {
            collector.clear();
            get.apply(bad);
            Thread.sleep(50);
            SpanRec root = collector.stream().filter(s -> s.parentId() == null).findFirst().orElseThrow();
            System.out.println("sent " + bad.substring(0, 20) + "...  -> shop started a new trace " + root.traceId().substring(0, 8)
                    + "...: " + !root.traceId().equals(caller.traceId()));
        }
        shop.stop(0); pricing.stop(0); threads.close();
    }

    static double ms(long n) { return n / 1_000_000.0; }
    static String shortName(SpanRec s) { return s.name().replaceAll("http://[^/]+", ""); }

    static void printTree(List<SpanRec> spans, String rootParent) {
        Map<String, List<SpanRec>> byParent = spans.stream().collect(Collectors.groupingBy(s -> String.valueOf(s.parentId())));
        long t0 = spans.stream().mapToLong(SpanRec::start).min().orElseThrow();
        System.out.printf("%-28s %7s %7s %7s%n", "span", "start", "dur ms", "self ms");
        walk(byParent.get(rootParent).get(0), 0, byParent, t0);
        // the critical path: from the root, keep following the child that finished last
        List<SpanRec> path = new ArrayList<>();
        for (SpanRec s = byParent.get(rootParent).get(0); s != null;
             s = byParent.getOrDefault(s.spanId(), List.of()).stream().max(Comparator.comparingLong(SpanRec::end)).orElse(null))
            path.add(s);
        System.out.println("critical path: " + path.stream().map(Propagation::shortName).collect(Collectors.joining(" -> ")));
        SpanRec slow = path.stream().max(Comparator.comparingDouble(s -> self(s, byParent))).orElseThrow();
        System.out.printf("slowest span on it: %s %s, self %.1f ms%n", slow.service(), shortName(slow), self(slow, byParent));
    }

    // self time = duration minus the union of the children's intervals (children can overlap)
    static double self(SpanRec s, Map<String, List<SpanRec>> byParent) {
        long covered = 0, until = s.start();
        for (SpanRec c : byParent.getOrDefault(s.spanId(), List.of()).stream().sorted(Comparator.comparingLong(SpanRec::start)).toList()) {
            long from = Math.max(c.start(), until), to = Math.min(c.end(), s.end());
            if (to > from) { covered += to - from; until = to; }
        }
        return ms(s.end() - s.start() - covered);
    }

    static void walk(SpanRec s, int depth, Map<String, List<SpanRec>> byParent, long t0) {
        System.out.printf("%-28s %7.1f %7.1f %7.1f%n", "  ".repeat(depth) + s.service() + ": " + shortName(s),
                ms(s.start() - t0), ms(s.end() - s.start()), self(s, byParent));
        byParent.getOrDefault(s.spanId(), List.of()).stream().sorted(Comparator.comparingLong(SpanRec::start))
                .forEach(c -> walk(c, depth + 1, byParent, t0));
    }
}
