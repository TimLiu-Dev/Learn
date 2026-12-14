import kotlinx.serialization.json.*
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.time.Duration

// Part 1: a chat request, the model's statelessness, and a streamed answer.
val http: HttpClient = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build()

fun msg(role: String, content: String) = buildJsonObject { put("role", role); put("content", content) }

fun request(url: String, messages: List<JsonObject>, maxTokens: Int, stream: Boolean): HttpRequest {
    val body = buildJsonObject {
        put("model", "fake-1")
        put("max_tokens", maxTokens)                  // a hard cap on what you pay for
        put("stream", stream)
        put("messages", JsonArray(messages))
    }
    return HttpRequest.newBuilder(URI(url))
        .header("Content-Type", "application/json")
        .timeout(Duration.ofSeconds(60))              // on JDK 26 this covers the whole body too
        .POST(HttpRequest.BodyPublishers.ofString(body.toString()))
        .build()
}

fun chat(url: String, messages: List<JsonObject>): JsonObject {
    val resp = http.send(request(url, messages, 100, stream = false), HttpResponse.BodyHandlers.ofString())
    check(resp.statusCode() == 200) { "HTTP ${resp.statusCode()}: ${resp.body()}" }
    return Json.parseToJsonElement(resp.body()).jsonObject
}

fun text(reply: JsonObject) = reply["message"]!!.jsonObject["content"]!!.jsonPrimitive.content

fun stream(url: String, messages: List<JsonObject>, maxTokens: Int) {
    val start = System.nanoTime()
    fun ms() = (System.nanoTime() - start) / 1_000_000
    var event = "message"
    var first = -1L
    http.send(request(url, messages, maxTokens, stream = true), HttpResponse.BodyHandlers.ofLines()).body().use { lines ->
        lines.forEach { line ->
            when {
                line.startsWith("event: ") -> event = line.removePrefix("event: ")
                line.startsWith("data: ") -> {
                    val data = Json.parseToJsonElement(line.removePrefix("data: ")).jsonObject
                    if (event == "delta") {
                        if (first < 0) first = ms()
                        print(data["text"]!!.jsonPrimitive.content)
                        System.out.flush()                    // show each token as it arrives
                    } else if (event == "done") {
                        println()
                        println("first token after $first ms, done after ${ms()} ms")
                        println("stop_reason=${data["stop_reason"]!!.jsonPrimitive.content} usage=${data["usage"]}")
                    }
                }
                line.isEmpty() -> event = "message"           // a blank line ends one event
            }
        }
    }
}

fun main() {
    FakeLlm(tokenDelayMs = 40).use { llm ->
        val hello = listOf(msg("user", "My name is Ada."))
        val r1 = chat(llm.url, hello)
        println("1: ${text(r1)}\n   usage=${r1["usage"]}")

        val r2 = chat(llm.url, listOf(msg("user", "What is my name?")))     // a fresh request
        println("2: ${text(r2)}\n   usage=${r2["usage"]}")

        val history = hello + msg("assistant", text(r1)) + msg("user", "What is my name?")
        val r3 = chat(llm.url, history)                                      // the whole conversation again
        println("3: ${text(r3)}\n   usage=${r3["usage"]}")

        print("4: ")
        stream(llm.url, history + msg("assistant", text(r3)) + msg("user", "Tell me about yourself."), maxTokens = 12)
    }
}
