import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.concurrent.ThreadLocalRandom;
import java.util.stream.Stream;

// Part 1: retry 429/503 politely (Retry-After, else backoff with jitter), and a timeout on a slow stream.
public class Retry {
    static final HttpClient CLIENT = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();

    static HttpRequest post(String url, String body, Duration timeout) {
        return HttpRequest.newBuilder(URI.create(url))
            .header("Content-Type", "application/json")
            .timeout(timeout)
            .POST(HttpRequest.BodyPublishers.ofString(body))
            .build();
    }

    static HttpResponse<String> sendWithRetry(HttpRequest req, int maxAttempts) throws Exception {
        long start = System.nanoTime();
        for (int attempt = 1; ; attempt++) {
            HttpResponse<String> resp = CLIENT.send(req, HttpResponse.BodyHandlers.ofString());
            int code = resp.statusCode();
            long elapsed = (System.nanoTime() - start) / 1_000_000;
            boolean retryable = code == 429 || code == 503;      // 400, 401, 403...: retrying can't help
            if (!retryable || attempt == maxAttempts) {
                System.out.println("attempt " + attempt + " at " + elapsed + " ms: " + code + ", giving the answer back");
                return resp;
            }
            Long retryAfter = resp.headers().firstValue("Retry-After").map(s -> Long.parseLong(s) * 1000).orElse(null);
            long wait = (retryAfter != null ? retryAfter : 250L << attempt)       // server's hint, else backoff
                + ThreadLocalRandom.current().nextLong(0, 100);                   // plus jitter
            System.out.println("attempt " + attempt + " at " + elapsed + " ms: " + code + ", Retry-After="
                + (retryAfter != null ? retryAfter / 1000 : "none") + ", waiting ~" + wait / 100 * 100 + " ms");
            Thread.sleep(wait);
        }
    }

    public static void main(String[] args) throws Exception {
        String body = "{\"model\":\"fake-1\",\"max_tokens\":50,\"messages\":[{\"role\":\"user\",\"content\":\"Hi\"}]}";
        try (FakeLlm llm = new FakeLlm(2, 0)) {
            HttpResponse<String> resp = sendWithRetry(post(llm.url(), body, Duration.ofSeconds(30)), 4);
            System.out.println(resp.body());
        }
        try (FakeLlm llm = new FakeLlm(0, 200)) {                // 200 ms per token: 18 tokens take ~3.6 s
            String streaming = body.replace("\"max_tokens\"", "\"stream\":true,\"max_tokens\"");
            long start = System.nanoTime();
            try (Stream<String> lines = CLIENT.send(post(llm.url(), streaming, Duration.ofSeconds(1)),
                    HttpResponse.BodyHandlers.ofLines()).body()) {
                lines.filter(l -> l.startsWith("data: ")).forEach(l -> System.out.print("."));
            } catch (Exception e) {
                System.out.println("\nafter " + (System.nanoTime() - start) / 1_000_000 + " ms: " + e);
            }
        }
    }
}
