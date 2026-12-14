import java.util.*;
import java.util.function.Function;

// A tiny tracer in OpenTelemetry's shape: resource, spans (kind, attributes, events, status),
// a current-span context, an exporter, and logs that carry the trace and span ids.
// Time is a fake clock in ms and ids come from a seeded Random, so every run prints the same.
public class Otel {
    enum Kind { INTERNAL, SERVER, CLIENT }
    enum Status { UNSET, ERROR, OK }

    static class Tracer {
        private final Map<String, String> resource;
        private final Random random;
        private final ThreadLocal<Span> current = new ThreadLocal<>();   // the "context": which span is active here
        long now = 0;                                                     // the fake clock
        final List<String> exported = new ArrayList<>();

        Tracer(Map<String, String> resource, long seed) { this.resource = resource; this.random = new Random(seed); }

        String hex(int bytes) {
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < bytes; i++) sb.append("%02x".formatted(random.nextInt(256)));
            return sb.toString();
        }

        class Span {
            final String name, traceId, parentId, spanId;
            final Kind kind;
            final long start = now;
            final Map<String, Object> attributes = new LinkedHashMap<>();
            final List<String> events = new ArrayList<>();
            private Status status = Status.UNSET;
            private String description;
            private boolean ended;

            Span(String name, Kind kind, String traceId, String parentId) {
                this.name = name; this.kind = kind; this.traceId = traceId; this.parentId = parentId;
                this.spanId = hex(8);
            }

            void setAttribute(String key, Object value) { if (!ended) attributes.put(key, value); }
            void addEvent(String name) { if (!ended) events.add("\"" + name + "@" + now + "\""); }

            void setStatus(Status code) { setStatus(code, null); }
            void setStatus(Status code, String desc) {
                if (ended || code == Status.UNSET || status == Status.OK) return;   // the spec's three rules
                status = code;
                description = code == Status.ERROR ? desc : null;
            }

            void end() {
                if (ended) return;
                ended = true;
                StringJoiner attrs = new StringJoiner(",");
                attributes.forEach((k, v) -> attrs.add("\"" + k + "\":" + (v instanceof String ? "\"" + v + "\"" : v)));
                exported.add("{\"name\":\"" + name + "\",\"kind\":\"" + kind + "\",\"trace_id\":\"" + traceId
                        + "\",\"span_id\":\"" + spanId + "\",\"parent_span_id\":" + (parentId == null ? "null" : "\"" + parentId + "\"")
                        + ",\"start\":" + start + ",\"end\":" + now + ",\"status\":\"" + status
                        + (description == null ? "" : ": " + description) + "\",\"attributes\":{" + attrs + "},\"events\":" + events + "}");
            }
        }

        <T> T inSpan(String name, Kind kind, Function<Span, T> block) {
            Span parent = current.get();
            Span span = new Span(name, kind, parent != null ? parent.traceId : hex(16), parent != null ? parent.spanId : null);
            current.set(span);
            try {
                return block.apply(span);
            } catch (RuntimeException e) {
                span.addEvent("exception: " + e.getMessage());
                span.setStatus(Status.ERROR, e.getMessage());
                throw e;
            } finally {
                span.end();
                current.set(parent);
            }
        }

        String resourceJson() {
            StringJoiner j = new StringJoiner(",", "{\"resource\":{", "}}");
            resource.forEach((k, v) -> j.add("\"" + k + "\":\"" + v + "\""));
            return j.toString();
        }

        // Log correlation: every log line carries the active trace and span ids
        void log(String level, String msg) {
            Span s = current.get();
            System.out.println("{\"level\":\"" + level + "\",\"msg\":\"" + msg + "\",\"trace_id\":\"" + (s == null ? null : s.traceId)
                    + "\",\"span_id\":\"" + (s == null ? null : s.spanId) + "\",\"service\":\"" + resource.get("service.name") + "\"}");
        }
    }

    public static void main(String[] args) {
        Map<String, String> resource = new LinkedHashMap<>();
        resource.put("service.name", "shop");
        resource.put("service.version", "1.4.2");
        Tracer tracer = new Tracer(resource, 7);
        Tracer.Span[] leaked = new Tracer.Span[1];
        System.out.println("== logs");
        tracer.inSpan("GET /checkout", Kind.SERVER, server -> {
            server.setAttribute("http.request.method", "GET");
            server.setAttribute("url.path", "/checkout");
            tracer.log("INFO", "checkout started");
            tracer.now += 2;
            tracer.inSpan("load cart", Kind.INTERNAL, cart -> {
                tracer.now += 5;
                cart.addEvent("cache miss");
                tracer.now += 30;
                cart.setAttribute("cart.items", 3);
                return null;
            });
            tracer.inSpan("POST /charge", Kind.CLIENT, charge -> {
                tracer.now += 120;
                charge.setAttribute("http.response.status_code", 503);
                charge.setStatus(Status.ERROR);                          // 5xx: Error, no description needed
                tracer.log("WARN", "payment service answered 503");
                return null;
            });
            server.setAttribute("http.response.status_code", 502);
            server.setStatus(Status.ERROR);
            server.setStatus(Status.UNSET);                              // ignored: Unset never overwrites
            tracer.now += 1;
            leaked[0] = server;
            return null;
        });
        leaked[0].setAttribute("late", true);                           // ignored: the span has ended
        tracer.inSpan("health check", Kind.INTERNAL, h -> { h.setStatus(Status.OK); h.setStatus(Status.ERROR, "flaky"); return null; });
        System.out.println("== one export batch: the resource once, then spans in the order they ended");
        System.out.println(tracer.resourceJson());
        tracer.exported.forEach(System.out::println);
    }
}
