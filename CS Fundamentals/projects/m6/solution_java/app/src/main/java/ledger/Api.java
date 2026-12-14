package ledger;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import ledger.Model.NewAccount;
import ledger.Model.TransferRequest;
import ledger.Model.TransferResult;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** The HTTP face of the ledger: routing, JSON in and out, and RFC 9457 problem responses. */
final class Api {
    static final String PROBLEMS = "https://ledger.example/problems/";

    /** A request we refuse, carried up to one place that turns it into a problem+json response. */
    static final class Problem extends RuntimeException {
        final int status;
        final String code;
        final String field;

        Problem(int status, String code, String detail, String field) {
            super(detail);
            this.status = status;
            this.code = code;
            this.field = field;
        }

        static Problem invalid(String field, String detail) {
            return new Problem(400, "validation", detail, field);
        }
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    record ProblemBody(String type, String title, int status, String detail, String field) {}

    private final JsonMapper json = JsonMapper.builder().build();
    private final Ledger ledger;
    private final HttpServer server;
    private final ExecutorService pool = Executors.newVirtualThreadPerTaskExecutor();   // L28

    Api(Ledger ledger, int port) throws IOException {
        this.ledger = ledger;
        server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), port), 0);
        server.createContext("/", exchange -> {
            try (exchange) {
                handle(exchange);
            }
        });
        server.setExecutor(pool);
    }

    void start() {
        server.start();
    }

    void stop() {
        server.stop(1);
        pool.close();
    }

    int port() {
        return server.getAddress().getPort();
    }

    // ---- routing ----

    private void handle(HttpExchange ex) throws IOException {
        try {
            route(ex);
        } catch (Problem p) {
            problem(ex, p);
        } catch (JacksonException e) {
            problem(ex, new Problem(400, "malformed-json", "the body is not valid JSON: " + e.getOriginalMessage(), null));
        } catch (Exception e) {
            e.printStackTrace();
            problem(ex, new Problem(500, "internal", e.toString(), null));
        }
    }

    private void route(HttpExchange ex) throws Exception {
        String path = ex.getRequestURI().getPath();
        String method = ex.getRequestMethod();
        String[] parts = path.split("/", -1);                       // "/accounts/7" -> ["", "accounts", "7"]
        switch (path) {
            case "/accounts" -> {
                allow(ex, "POST");
                createAccount(ex);
            }
            case "/transfers" -> {
                if (method.equals("GET")) listTransfers(ex);
                else {
                    allow(ex, "GET, POST");
                    transfer(ex);
                }
            }
            case "/audit" -> {
                allow(ex, "GET");
                send(ex, 200, ledger.audit());
            }
            case "/health" -> {
                allow(ex, "GET");
                send(ex, 200, ledger.health());
            }
            default -> {
                if (parts.length == 3 && parts[1].equals("accounts")) {
                    allow(ex, "GET");
                    Long id = parseId(parts[2]);
                    var account = id == null ? null : ledger.account(id).orElse(null);
                    if (account == null) throw notFound(path);
                    send(ex, 200, account);
                } else {
                    throw notFound(path);
                }
            }
        }
    }

    private static void allow(HttpExchange ex, String methods) {
        if (!methods.contains(ex.getRequestMethod())) {
            ex.getResponseHeaders().set("Allow", methods);
            throw new Problem(405, "method-not-allowed", ex.getRequestMethod() + " is not supported here", null);
        }
    }

    private static Problem notFound(String path) {
        return new Problem(404, "not-found", "no resource at " + path, null);
    }

    // ---- handlers ----

    private void createAccount(HttpExchange ex) throws Exception {
        JsonNode body = body(ex);
        String owner = text(body, "owner", 100, true).strip();
        if (owner.isEmpty()) throw Problem.invalid("owner", "owner must not be blank");
        String currency = text(body, "currency", 3, true);
        if (!currency.matches("[A-Z]{3}")) {
            throw Problem.invalid("currency", "currency must be three capital letters (ISO 4217), got '" + currency + "'");
        }
        long opening = money(body, "openingBalance", 0);
        var account = ledger.createAccount(new NewAccount(owner, currency, opening));
        ex.getResponseHeaders().set("Location", "/accounts/" + account.id());
        send(ex, 201, account);
    }

    private void transfer(HttpExchange ex) throws Exception {
        String key = ex.getRequestHeaders().getFirst("Idempotency-Key");
        if (key == null || key.isBlank() || key.length() > 255) {
            throw new Problem(400, "missing-idempotency-key",
                "POST /transfers needs an Idempotency-Key header of 1 to 255 characters", null);
        }
        JsonNode body = body(ex);
        long from = id(body, "from");
        long to = id(body, "to");
        if (from == to) throw Problem.invalid("to", "from and to must be different accounts");
        long amount = money(body, "amount", 1);
        String memo = text(body, "memo", 140, false);

        switch (ledger.transfer(key, new TransferRequest(from, to, amount, memo))) {
            case TransferResult.Done(var t, var replayed) -> {
                if (replayed) ex.getResponseHeaders().set("Idempotent-Replayed", "true");
                send(ex, 201, t);
            }
            case TransferResult.InsufficientFunds(var balance) -> throw new Problem(409, "insufficient-funds",
                "account " + from + " has " + balance + " but the transfer needs " + amount, null);
            case TransferResult.UnknownAccount(var field, var id) -> throw new Problem(422, "unknown-account",
                "there is no account " + id, field);
            case TransferResult.CurrencyMismatch(var a, var b) -> throw new Problem(422, "currency-mismatch",
                "cannot move " + a + " into a " + b + " account", null);
            case TransferResult.KeyReused() -> throw new Problem(422, "idempotency-key-reused",
                "this Idempotency-Key was already used for a different transfer", null);
        }
    }

    private void listTransfers(HttpExchange ex) throws Exception {
        Map<String, String> q = query(ex);
        Long account = q.containsKey("account") ? positive(q, "account") : null;
        Long after = q.containsKey("after") ? positive(q, "after") : null;
        int limit = 50;
        if (q.containsKey("limit")) {
            Long n = parseId(q.get("limit"));
            if (n == null || n > 100) throw Problem.invalid("limit", "limit must be 1 to 100, got '" + q.get("limit") + "'");
            limit = n.intValue();
        }
        var page = ledger.transfers(account, after, limit)
            .orElseThrow(() -> new Problem(404, "not-found", "there is no account " + account, null));
        send(ex, 200, page);
    }

    // ---- request parsing ----

    private JsonNode body(HttpExchange ex) throws IOException {
        JsonNode node = json.readTree(ex.getRequestBody().readAllBytes());
        if (node == null || !node.isObject()) {
            throw new Problem(400, "malformed-json", "the body must be a JSON object", null);
        }
        return node;
    }

    /** Money is a JSON integer of minor units. 12.5, 1e3 and "100" are all refused: no doubles, ever. */
    private static long money(JsonNode body, String field, long min) {
        JsonNode n = body.get(field);
        String rule = field + " must be a whole number of minor units from " + min + " to " + Model.MAX_AMOUNT;
        if (n == null || n.isNull()) throw Problem.invalid(field, field + " is required");
        if (!n.isIntegralNumber() || !n.canConvertToLong()) throw Problem.invalid(field, rule + ", got " + n);
        long v = n.longValue();
        if (v < min || v > Model.MAX_AMOUNT) throw Problem.invalid(field, rule + ", got " + v);
        return v;
    }

    private static long id(JsonNode body, String field) {
        JsonNode n = body.get(field);
        if (n == null || n.isNull()) throw Problem.invalid(field, field + " is required");
        if (!n.isIntegralNumber() || !n.canConvertToLong() || n.longValue() < 1) {
            throw Problem.invalid(field, field + " must be an account id (a positive integer), got " + n);
        }
        return n.longValue();
    }

    private static String text(JsonNode body, String field, int maxLength, boolean required) {
        JsonNode n = body.get(field);
        if (n == null || n.isNull()) {
            if (required) throw Problem.invalid(field, field + " is required");
            return null;
        }
        if (!n.isString()) throw Problem.invalid(field, field + " must be a string, got " + n);
        String s = n.stringValue();
        if (s.length() > maxLength) throw Problem.invalid(field, field + " must be at most " + maxLength + " characters");
        return s;
    }

    private static Map<String, String> query(HttpExchange ex) {
        Map<String, String> q = new HashMap<>();
        String raw = ex.getRequestURI().getRawQuery();
        if (raw == null) return q;
        for (String pair : raw.split("&")) {
            int eq = pair.indexOf('=');
            if (eq > 0) {
                q.put(URLDecoder.decode(pair.substring(0, eq), StandardCharsets.UTF_8),
                      URLDecoder.decode(pair.substring(eq + 1), StandardCharsets.UTF_8));
            }
        }
        return q;
    }

    private static Long positive(Map<String, String> q, String name) {
        Long n = parseId(q.get(name));
        if (n == null) throw Problem.invalid(name, name + " must be a positive integer, got '" + q.get(name) + "'");
        return n;
    }

    /** A positive long, or null for anything else ("abc", "0", "-3", "1.5"). */
    private static Long parseId(String s) {
        if (s == null || !s.matches("[0-9]{1,18}")) return null;
        long n = Long.parseLong(s);
        return n > 0 ? n : null;
    }

    // ---- responses ----

    private void send(HttpExchange ex, int status, Object value) throws IOException {
        write(ex, status, json.writeValueAsString(value), "application/json");
    }

    private void problem(HttpExchange ex, Problem p) throws IOException {
        String title = switch (p.status) {
            case 400 -> "Bad Request";
            case 404 -> "Not Found";
            case 405 -> "Method Not Allowed";
            case 409 -> "Conflict";
            case 422 -> "Unprocessable Content";
            default -> "Internal Server Error";
        };
        var body = new ProblemBody(PROBLEMS + p.code, title, p.status, p.getMessage(), p.field);
        write(ex, p.status, json.writeValueAsString(body), "application/problem+json");
    }

    private static void write(HttpExchange ex, int status, String body, String type) throws IOException {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        ex.getResponseHeaders().set("Content-Type", type);
        ex.sendResponseHeaders(status, bytes.length);
        try (OutputStream out = ex.getResponseBody()) {
            out.write(bytes);
        }
    }
}
