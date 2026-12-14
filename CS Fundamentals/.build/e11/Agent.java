import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.*;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.ObjectNode;

// Part 2: the tool-calling loop. The model asks, YOUR code checks and runs the tool, you send the result back.
public class Agent {
    static final JsonMapper JSON = JsonMapper.shared();
    static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();

    static ObjectNode tool(String name, String description) {
        ObjectNode t = JSON.createObjectNode().put("name", name).put("description", description);
        ObjectNode params = t.putObject("parameters").put("type", "object");      // JSON Schema for the arguments
        params.putObject("properties").putObject("order_id").put("type", "string").put("description", "digits only");
        params.putArray("required").add("order_id");
        return t;
    }

    static final ArrayNode TOOLS = JSON.createArrayNode()
        .add(tool("lookup_order", "Read the status of one order."))
        .add(tool("cancel_order", "Cancel an order and refund it."))
        .add(tool("track_parcel", "Ask the carrier where the parcel is."));

    static final Map<String, String> ORDERS = Map.of("42", "shipped on 2026-12-01", "7", "handed to the carrier");
    static final Set<String> CANCELLED = new HashSet<>();

    // Never trust the arguments: they are text the model generated.
    static String execute(String name, JsonNode args) {
        if (TOOLS.valueStream().noneMatch(t -> t.get("name").asString().equals(name))) return "ERROR: unknown tool " + name;
        JsonNode idNode = args.get("order_id");
        if (idNode == null || !idNode.isString()) return "ERROR: order_id must be a string";
        String id = idNode.asString();
        if (!id.matches("\\d{1,9}")) return "ERROR: order_id must be digits, got '" + id + "'";
        String status = ORDERS.get(id);
        if (status == null) return "ERROR: no order " + id;
        return switch (name) {
            case "lookup_order" -> "order " + id + ": " + status;
            case "cancel_order" -> CANCELLED.add(id) ? "order " + id + " cancelled, 30.00 refunded"   // idempotent: keyed by order id
                                                     : "order " + id + " was already cancelled, nothing refunded";
            case "track_parcel" -> "order " + id + ": pending";
            default -> throw new IllegalStateException("unreachable: " + name);
        };
    }

    static JsonNode ask(String url, List<JsonNode> messages) throws Exception {
        ObjectNode body = JSON.createObjectNode().put("model", "fake-1").put("max_tokens", 200);
        body.putArray("messages").addAll(messages);
        body.set("tools", TOOLS);
        HttpRequest req = HttpRequest.newBuilder(URI.create(url)).header("Content-Type", "application/json")
            .timeout(Duration.ofSeconds(60)).POST(HttpRequest.BodyPublishers.ofString(body.toString())).build();
        return JSON.readTree(HTTP.send(req, HttpResponse.BodyHandlers.ofString()).body());
    }

    static String runAgent(String url, String question, int maxSteps) throws Exception {
        System.out.println("Q: " + question);
        List<JsonNode> messages = new ArrayList<>(List.of(
            JSON.createObjectNode().put("role", "system").put("content", "You are a shop assistant. Use the tools."),
            JSON.createObjectNode().put("role", "user").put("content", question)));
        int tokens = 0;
        for (int step = 0; step < maxSteps; step++) {
            JsonNode reply = ask(url, messages);
            for (JsonNode n : reply.get("usage").values()) tokens += n.asInt();
            JsonNode message = reply.get("message");
            JsonNode calls = message.get("tool_calls");
            if (calls == null)
                return "A: " + message.get("content").asString() + "  (" + (step + 1) + " model calls, " + tokens + " tokens)";
            messages.add(message);                               // the assistant's tool request goes back too
            for (JsonNode c : calls.values()) {
                String name = c.get("name").asString();
                String result = execute(name, c.get("arguments"));
                System.out.println("   tool " + name + " " + c.get("arguments") + " -> " + result);
                messages.add(JSON.createObjectNode().put("role", "tool").put("tool_call_id", c.get("id").asString())
                    .put("name", name).put("content", result));
            }
        }
        return "A: (stopped: no answer after " + maxSteps + " model calls, " + tokens + " tokens)";
    }

    public static void main(String[] args) throws Exception {
        try (FakeLlm llm = new FakeLlm(0, 0)) {
            for (String q : List.of("Where is order 42?", "Where is my order?", "Cancel order 42, please.",
                                    "Cancel order 42, please.", "Track the parcel for order 7."))
                System.out.println(runAgent(llm.url(), q, 4));
        }
    }
}
