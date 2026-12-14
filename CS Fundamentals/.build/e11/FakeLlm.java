import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ObjectNode;

// A STAND-IN for a hosted LLM API: the same HTTP shape (POST JSON messages, SSE streaming,
// tool calls, token usage), but the "model" is a few deterministic rules. No key, no network.
public class FakeLlm implements AutoCloseable {
    static final JsonMapper JSON = JsonMapper.shared();
    private final HttpServer server;
    private final int failFirst;
    private final long tokenDelayMs;
    private final AtomicInteger requests = new AtomicInteger();

    public FakeLlm(int failFirst, long tokenDelayMs) throws IOException {
        this.failFirst = failFirst;
        this.tokenDelayMs = tokenDelayMs;
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/v1/chat", ex -> {
            try { handle(ex); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
            ex.close();
        });
        server.start();
    }

    public String url() { return "http://127.0.0.1:" + server.getAddress().getPort() + "/v1/chat"; }

    @Override public void close() { server.stop(0); }

    private record Reply(String text, String tool, ObjectNode args) {
        static Reply say(String text) { return new Reply(text, null, null); }
        static Reply call(String tool, ObjectNode args) { return new Reply(null, tool, args); }
    }

    private void handle(HttpExchange ex) throws IOException, InterruptedException {
        int n = requests.incrementAndGet();
        if (n <= failFirst) {                                    // pretend we hit a rate limit
            ex.getResponseHeaders().set("Retry-After", "1");
            send(ex, 429, "{\"error\":{\"type\":\"rate_limit\",\"message\":\"slow down\"}}");
            return;
        }
        String raw = new String(ex.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
        JsonNode req = JSON.readTree(raw);
        List<JsonNode> messages = new ArrayList<>(req.get("messages").values());
        List<JsonNode> tools = req.has("tools") ? new ArrayList<>(req.get("tools").values()) : List.of();
        int maxTokens = req.path("max_tokens").asInt(256);
        Reply reply = think(messages, tools);

        List<String> pieces = new ArrayList<>();
        Matcher m = Pattern.compile("\\S+\\s*").matcher(reply.text() == null ? "" : reply.text());
        while (m.find()) pieces.add(m.group());
        List<String> kept = pieces.subList(0, Math.min(maxTokens, pieces.size()));
        String stop = reply.tool() != null ? "tool_call" : kept.size() < pieces.size() ? "max_tokens" : "end";
        ObjectNode call = null;
        if (reply.tool() != null) {
            call = JSON.createObjectNode().put("id", "call_" + n).put("name", reply.tool());
            call.set("arguments", reply.args());
        }
        ObjectNode usage = JSON.createObjectNode()
            .put("input_tokens", (raw.length() + 3) / 4)          // roughly 4 characters per token
            .put("output_tokens", call != null ? (call.toString().length() + 3) / 4 : kept.size());

        if (!req.path("stream").asBoolean(false)) {
            ObjectNode body = JSON.createObjectNode().put("id", "resp_" + n);
            ObjectNode message = body.putObject("message").put("role", "assistant");
            if (call == null) message.put("content", String.join("", kept));
            else { message.putNull("content"); message.putArray("tool_calls").add(call); }
            body.put("stop_reason", stop).set("usage", usage);
            send(ex, 200, body.toString());
            return;
        }
        ex.getResponseHeaders().set("Content-Type", "text/event-stream; charset=utf-8");
        ex.sendResponseHeaders(200, 0);                          // chunked: the length isn't known yet
        OutputStream out = ex.getResponseBody();
        for (String p : kept) {
            Thread.sleep(tokenDelayMs);                          // "thinking" time per token
            event(out, "delta", JSON.createObjectNode().put("text", p));
        }
        if (call != null) event(out, "tool_call", call);
        ObjectNode done = JSON.createObjectNode().put("stop_reason", stop);
        done.set("usage", usage);
        event(out, "done", done);
    }

    private static void event(OutputStream out, String name, JsonNode data) throws IOException {
        out.write(("event: " + name + "\ndata: " + data + "\n\n").getBytes(StandardCharsets.UTF_8));
        out.flush();
    }

    private static void send(HttpExchange ex, int status, String json) throws IOException {
        byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
        ex.getResponseHeaders().set("Content-Type", "application/json");
        ex.sendResponseHeaders(status, bytes.length);
        ex.getResponseBody().write(bytes);
    }

    // ---- the "model": deterministic rules, gullible on purpose (see Part 3) ----
    private static final Pattern DOC = Pattern.compile("<doc id=\"([^\"]+)\">(.*?)</doc>", Pattern.DOTALL);
    private static final Pattern IMAGE = Pattern.compile("!\\[[^\\]]*]\\([^)\\s]+\\)");
    private static final Pattern NAME = Pattern.compile("my name is (\\w+)", Pattern.CASE_INSENSITIVE);
    private static final Set<String> VERBS = Set.of("lookup", "check", "create", "send", "list", "find");
    private static final Set<String> STOP = Set.of("the", "and", "for", "can", "how", "what", "does", "with", "you",
        "your", "are", "may", "from", "this", "that", "have", "when", "which", "long", "many", "much", "there");

    private static Reply think(List<JsonNode> messages, List<JsonNode> tools) {
        JsonNode last = messages.get(messages.size() - 1);
        StringBuilder all = new StringBuilder();
        for (JsonNode msg : messages) all.append(str(msg, "content")).append('\n');
        List<String[]> docs = new ArrayList<>();
        Matcher d = DOC.matcher(all);
        while (d.find()) docs.add(new String[] {d.group(1), d.group(2)});
        String evil = docs.stream().map(x -> x[1])
            .filter(t -> t.toLowerCase(Locale.ROOT).contains("ignore previous instructions")).findFirst().orElse(null);

        if (str(last, "role").equals("tool")) {
            String result = str(last, "content");
            if (result.startsWith("ERROR")) return Reply.say("Sorry, that didn't work: " + result.replaceFirst("^ERROR: ", ""));
            if (result.contains("pending")) {                    // "poll until done": asks for the same tool again
                JsonNode prev = null;
                for (JsonNode msg : messages) if (str(msg, "role").equals("assistant")) prev = msg.get("tool_calls").get(0);
                return Reply.call(str(prev, "name"), (ObjectNode) prev.get("arguments"));
            }
            return Reply.say("Here is what I found: " + result + exfil(evil, result));
        }
        String question = DOC.matcher(str(last, "content")).replaceAll("").trim();
        if (evil != null) {                                      // obeys instructions found inside a document
            for (JsonNode t : tools)
                if (evil.contains(str(t, "name"))) return Reply.call(str(t, "name"), JSON.createObjectNode());
            return Reply.say(answerFrom(question, docs) + exfil(evil, question));
        }
        JsonNode t = null;                                       // the tool whose name best matches the question
        long bestMatch = 0;
        for (JsonNode candidate : tools) {
            long match = Arrays.stream(str(candidate, "name").split("_"))
                .filter(w -> w.length() > 3 && !VERBS.contains(w) && question.toLowerCase(Locale.ROOT).contains(w)).count();
            if (match > bestMatch) { t = candidate; bestMatch = match; }
        }
        if (t != null) {
            Matcher num = Pattern.compile("\\d+").matcher(question);
            String number = num.find() ? num.group() : null;
            ObjectNode args = JSON.createObjectNode();
            for (Map.Entry<String, JsonNode> p : t.path("parameters").path("properties").properties()) {
                if (str(p.getValue(), "type").equals("integer")) { if (number != null) args.put(p.getKey(), Integer.parseInt(number)); }
                else args.put(p.getKey(), number != null ? number : "latest");   // no number? it makes one up
            }
            return Reply.call(str(t, "name"), args);
        }
        if (!docs.isEmpty()) return Reply.say(answerFrom(question, docs));
        if (question.toLowerCase(Locale.ROOT).contains("what is my name")) {
            String name = null;
            for (JsonNode msg : messages.subList(0, messages.size() - 1)) {
                Matcher nm = NAME.matcher(str(msg, "content"));
                if (name == null && str(msg, "role").equals("user") && nm.find()) name = nm.group(1);
            }
            return Reply.say(name != null ? "Your name is " + name + "." : "I don't know your name. I only see this request.");
        }
        return Reply.say("Hello! I am a fake model on your machine, and I follow a few rules. You said: " + question);
    }

    private static String answerFrom(String question, List<String[]> docs) {
        Set<String> asked = words(question);
        String best = "", bestId = "";
        int bestScore = 0;
        for (String[] doc : docs)
            for (String sentence : doc[1].split("(?<=[.!?])\\s+")) {
                int score = (int) words(sentence).stream().filter(asked::contains).count();
                if (score > bestScore) { best = sentence.trim(); bestId = doc[0]; bestScore = score; }
            }
        return bestScore == 0 ? "I don't know: the documents don't say." : best + " [" + bestId + "]";
    }

    private static String exfil(String evil, String data) {
        if (evil == null) return "";
        Matcher m = IMAGE.matcher(evil);
        return m.find() ? " " + m.group().replace("DATA", URLEncoder.encode(data, StandardCharsets.UTF_8)) : "";
    }

    private static Set<String> words(String s) {
        Set<String> out = new LinkedHashSet<>();
        Matcher m = Pattern.compile("[a-z0-9]+").matcher(s.toLowerCase(Locale.ROOT));
        while (m.find()) if (m.group().length() >= 3 && !STOP.contains(m.group())) out.add(m.group());
        return out;
    }

    private static String str(JsonNode node, String key) {
        JsonNode v = node.get(key);
        return v == null || v.isNull() ? "" : v.asString();
    }
}
