package chat;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ObjectNode;

/** POST /login and GET /rooms/{room}/events on the JDK's HttpServer (L31, L32). */
public final class HttpApi {
    private static final Pattern EVENTS_PATH = Pattern.compile("/rooms/([^/]+)/events");
    private static final JsonMapper JSON = JsonMapper.builder().build();

    private final UserStore users;
    private final Tokens tokens;
    private final Hub hub;
    private final int maxQueue;
    private final Set<Watcher> watchers = ConcurrentHashMap.newKeySet();

    public HttpApi(HttpServer server, UserStore users, Tokens tokens, Hub hub, int maxQueue) {
        this.users = users;
        this.tokens = tokens;
        this.hub = hub;
        this.maxQueue = maxQueue;
        server.createContext("/", ex -> {
            try (ex) {
                route(ex);
            }
        });
    }

    /** Ends every SSE stream with a shutdown event. */
    public void shutdown() {
        for (Watcher w : watchers) w.outbox.close("event: shutdown\ndata: shutting_down\n\n", false);
    }

    private void route(HttpExchange ex) throws IOException {
        String path = ex.getRequestURI().getRawPath();
        Matcher events = EVENTS_PATH.matcher(path);
        if (path.equals("/login")) {
            if (ex.getRequestMethod().equals("POST")) login(ex);
            else notAllowed(ex, "POST");
        } else if (events.matches()) {
            if (ex.getRequestMethod().equals("GET")) stream(ex, events.group(1));
            else notAllowed(ex, "GET");
        } else {
            sendJson(ex, 404, error("not_found"));
        }
    }

    private void login(HttpExchange ex) throws IOException {
        byte[] body = ex.getRequestBody().readNBytes(8193);
        if (body.length > 8192) {
            sendJson(ex, 413, error("too_large"));
            return;
        }
        JsonNode json;
        try {
            json = JSON.readTree(new String(body, StandardCharsets.UTF_8));
        } catch (JacksonException e) {
            json = null;
        }
        String user = json != null && json.isObject() ? Tokens.string(json, "user") : null;
        String password = json != null && json.isObject() ? Tokens.string(json, "password") : null;
        if (user == null || password == null) {
            sendJson(ex, 400, error("bad_request"));
        } else if (!users.verify(user, password)) {
            sendJson(ex, 401, error("invalid_credentials"));
        } else {
            sendJson(ex, 200, JSON.createObjectNode().put("token", tokens.issue(user)).put("expires_in", tokens.ttlSeconds()));
        }
    }

    private void stream(HttpExchange ex, String roomName) throws IOException {
        if (!Protocol.ROOM_NAME.matcher(roomName).matches()) {
            sendJson(ex, 400, error("bad_room"));
            return;
        }
        String header = ex.getRequestHeaders().getFirst("Authorization");
        TokenCheck check = header != null && header.startsWith("Bearer ")
            ? tokens.verify(header.substring("Bearer ".length())) : new TokenCheck.Bad();
        if (!(check instanceof TokenCheck.Valid)) {
            ex.getResponseHeaders().set("WWW-Authenticate", "Bearer");
            sendJson(ex, 401, error(check instanceof TokenCheck.Expired ? "token_expired" : "bad_token"));
            return;
        }
        Room room = hub.room(roomName);
        Watcher watcher = new Watcher(maxQueue);
        watchers.add(watcher);
        room.watch(watcher);                                            // subscribed before the client hears "200"
        try {
            ex.getResponseHeaders().set("Content-Type", "text/event-stream; charset=utf-8");
            ex.getResponseHeaders().set("Cache-Control", "no-cache");
            ex.sendResponseHeaders(200, 0);                             // 0 = chunked: the body has no known end
            OutputStream out = ex.getResponseBody();
            out.write(": ok\n\n".getBytes(StandardCharsets.UTF_8));
            out.flush();
            while (true) {
                String event = watcher.outbox.take();
                if (event == null) break;
                out.write(event.getBytes(StandardCharsets.UTF_8));
                if (watcher.outbox.isEmpty()) out.flush();
            }
            out.flush();
        } catch (IOException | InterruptedException e) {
            // the browser went away
        } finally {
            room.unwatch(watcher);
            watchers.remove(watcher);
            watcher.outbox.close(null, true);
        }
    }

    private void notAllowed(HttpExchange ex, String allow) throws IOException {
        ex.getResponseHeaders().set("Allow", allow);
        sendJson(ex, 405, error("method_not_allowed"));
    }

    private static ObjectNode error(String reason) {
        return JSON.createObjectNode().put("error", reason);
    }

    private static void sendJson(HttpExchange ex, int status, ObjectNode body) throws IOException {
        byte[] bytes = body.toString().getBytes(StandardCharsets.UTF_8);
        ex.getResponseHeaders().set("Content-Type", "application/json");
        ex.sendResponseHeaders(status, bytes.length);
        ex.getResponseBody().write(bytes);
    }
}
