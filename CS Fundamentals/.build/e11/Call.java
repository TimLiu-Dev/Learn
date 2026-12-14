import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ObjectNode;

// Part 1: a chat request, the model's statelessness, and a streamed answer.
// Run: java -cp <jackson jars> Call.java   (FakeLlm.java sits next to it: JEP 458)
public class Call {
    static final JsonMapper JSON = JsonMapper.shared();
    static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();

    static ObjectNode msg(String role, String content) {
        return JSON.createObjectNode().put("role", role).put("content", content);
    }

    static HttpRequest request(String url, List<ObjectNode> messages, int maxTokens, boolean stream) {
        ObjectNode body = JSON.createObjectNode()
            .put("model", "fake-1")
            .put("max_tokens", maxTokens)                 // a hard cap on what you pay for
            .put("stream", stream);
        body.putArray("messages").addAll(messages);
        return HttpRequest.newBuilder(URI.create(url))
            .header("Content-Type", "application/json")
            .timeout(Duration.ofSeconds(60))              // on JDK 26 this covers the whole body too
            .POST(HttpRequest.BodyPublishers.ofString(body.toString()))
            .build();
    }

    static JsonNode chat(String url, List<ObjectNode> messages) throws Exception {
        HttpResponse<String> resp = HTTP.send(request(url, messages, 100, false), HttpResponse.BodyHandlers.ofString());
        if (resp.statusCode() != 200) throw new IllegalStateException("HTTP " + resp.statusCode() + ": " + resp.body());
        return JSON.readTree(resp.body());
    }

    static String text(JsonNode reply) { return reply.get("message").get("content").asString(); }

    static void stream(String url, List<ObjectNode> messages, int maxTokens) throws Exception {
        long start = System.nanoTime();
        String event = "message";
        long first = -1;
        HttpResponse<Stream<String>> resp = HTTP.send(request(url, messages, maxTokens, true), HttpResponse.BodyHandlers.ofLines());
        try (Stream<String> lines = resp.body()) {
            for (String line : (Iterable<String>) lines::iterator) {
                long ms = (System.nanoTime() - start) / 1_000_000;
                if (line.startsWith("event: ")) event = line.substring("event: ".length());
                else if (line.startsWith("data: ")) {
                    JsonNode data = JSON.readTree(line.substring("data: ".length()));
                    if (event.equals("delta")) {
                        if (first < 0) first = ms;
                        System.out.print(data.get("text").asString());
                        System.out.flush();                      // show each token as it arrives
                    } else if (event.equals("done")) {
                        System.out.println();
                        System.out.println("first token after " + first + " ms, done after " + ms + " ms");
                        System.out.println("stop_reason=" + data.get("stop_reason").asString() + " usage=" + data.get("usage"));
                    }
                } else if (line.isEmpty()) event = "message";   // a blank line ends one event
            }
        }
    }

    public static void main(String[] args) throws Exception {
        try (FakeLlm llm = new FakeLlm(0, 40)) {
            List<ObjectNode> hello = List.of(msg("user", "My name is Ada."));
            JsonNode r1 = chat(llm.url(), hello);
            System.out.println("1: " + text(r1) + "\n   usage=" + r1.get("usage"));

            JsonNode r2 = chat(llm.url(), List.of(msg("user", "What is my name?")));   // a fresh request
            System.out.println("2: " + text(r2) + "\n   usage=" + r2.get("usage"));

            List<ObjectNode> history = new ArrayList<>(hello);                         // the whole conversation again
            history.add(msg("assistant", text(r1)));
            history.add(msg("user", "What is my name?"));
            JsonNode r3 = chat(llm.url(), history);
            System.out.println("3: " + text(r3) + "\n   usage=" + r3.get("usage"));

            history.add(msg("assistant", text(r3)));
            history.add(msg("user", "Tell me about yourself."));
            System.out.print("4: ");
            stream(llm.url(), history, 12);
        }
    }
}
