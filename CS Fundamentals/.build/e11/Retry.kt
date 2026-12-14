import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.time.Duration
import kotlin.random.Random

// Part 1: retry 429/503 politely (Retry-After, else backoff with jitter), and a timeout on a slow stream.
val client: HttpClient = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build()

fun post(url: String, body: String, timeout: Duration): HttpRequest = HttpRequest.newBuilder(URI(url))
    .header("Content-Type", "application/json")
    .timeout(timeout)
    .POST(HttpRequest.BodyPublishers.ofString(body))
    .build()

fun sendWithRetry(req: HttpRequest, maxAttempts: Int = 4): HttpResponse<String> {
    val start = System.nanoTime()
    var attempt = 1
    while (true) {
        val resp = client.send(req, HttpResponse.BodyHandlers.ofString())
        val code = resp.statusCode()
        val elapsed = (System.nanoTime() - start) / 1_000_000
        val retryable = code == 429 || code == 503            // 400, 401, 403...: retrying can't help
        if (!retryable || attempt == maxAttempts) {
            println("attempt $attempt at $elapsed ms: $code, giving the answer back")
            return resp
        }
        val retryAfter = resp.headers().firstValue("Retry-After").map { it.toLong() * 1000 }.orElse(null)
        val wait = (retryAfter ?: (250L shl attempt)) + Random.nextLong(0, 100)   // server's hint, else backoff; plus jitter
        println("attempt $attempt at $elapsed ms: $code, Retry-After=${retryAfter?.div(1000) ?: "none"}, waiting ~${wait / 100 * 100} ms")
        Thread.sleep(wait)
        attempt++
    }
}

fun main() {
    val body = """{"model":"fake-1","max_tokens":50,"messages":[{"role":"user","content":"Hi"}]}"""
    FakeLlm(failFirst = 2).use { llm ->
        val resp = sendWithRetry(post(llm.url, body, Duration.ofSeconds(30)))
        println(resp.body())
    }
    FakeLlm(tokenDelayMs = 200).use { llm ->                   // 200 ms per token: 18 tokens take ~3.6 s
        val streaming = body.replace("\"max_tokens\"", "\"stream\":true,\"max_tokens\"")
        val start = System.nanoTime()
        try {
            client.send(post(llm.url, streaming, Duration.ofSeconds(1)), HttpResponse.BodyHandlers.ofLines()).body().use { lines ->
                lines.filter { it.startsWith("data: ") }.forEach { print(".") }
            }
        } catch (e: Exception) {
            println("\nafter ${(System.nanoTime() - start) / 1_000_000} ms: $e")
        }
    }
}
