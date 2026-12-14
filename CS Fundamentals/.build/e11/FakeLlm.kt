import com.sun.net.httpserver.HttpExchange
import com.sun.net.httpserver.HttpServer
import kotlinx.serialization.json.*
import java.net.InetSocketAddress
import java.net.URLEncoder
import java.util.concurrent.atomic.AtomicInteger

// A STAND-IN for a hosted LLM API: the same HTTP shape (POST JSON messages, SSE streaming,
// tool calls, token usage), but the "model" is a few deterministic rules. No key, no network.
class FakeLlm(private val failFirst: Int = 0, private val tokenDelayMs: Long = 0) : AutoCloseable {
    private val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
    private val requests = AtomicInteger()
    val url get() = "http://127.0.0.1:${server.address.port}/v1/chat"

    init {
        server.createContext("/v1/chat") { ex -> handle(ex); ex.close() }
        server.start()
    }

    override fun close() = server.stop(0)

    private class Reply(val text: String? = null, val tool: String? = null, val args: JsonObject? = null)

    private fun handle(ex: HttpExchange) {
        val n = requests.incrementAndGet()
        if (n <= failFirst) {                                    // pretend we hit a rate limit
            ex.responseHeaders["Retry-After"] = "1"
            return send(ex, 429, """{"error":{"type":"rate_limit","message":"slow down"}}""")
        }
        val raw = ex.requestBody.readAllBytes().decodeToString()
        val req = Json.parseToJsonElement(raw).jsonObject
        val messages = req["messages"]!!.jsonArray.map { it.jsonObject }
        val tools = req["tools"]?.jsonArray?.map { it.jsonObject } ?: emptyList()
        val maxTokens = req["max_tokens"]?.jsonPrimitive?.int ?: 256
        val reply = think(messages, tools)

        val pieces = Regex("""\S+\s*""").findAll(reply.text ?: "").map { it.value }.toList()
        val kept = pieces.take(maxTokens)
        val stop = when { reply.tool != null -> "tool_call"; kept.size < pieces.size -> "max_tokens"; else -> "end" }
        val call = reply.tool?.let { buildJsonObject { put("id", "call_$n"); put("name", it); put("arguments", reply.args!!) } }
        val usage = buildJsonObject {
            put("input_tokens", (raw.length + 3) / 4)               // roughly 4 characters per token
            put("output_tokens", if (call != null) (call.toString().length + 3) / 4 else kept.size)
        }

        if (req["stream"]?.jsonPrimitive?.boolean != true) {
            val body = buildJsonObject {
                put("id", "resp_$n")
                putJsonObject("message") {
                    put("role", "assistant")
                    put("content", if (call == null) kept.joinToString("") else null)
                    if (call != null) putJsonArray("tool_calls") { add(call) }
                }
                put("stop_reason", stop)
                put("usage", usage)
            }
            return send(ex, 200, body.toString())
        }
        ex.responseHeaders["Content-Type"] = "text/event-stream; charset=utf-8"
        ex.sendResponseHeaders(200, 0)                           // chunked: the length isn't known yet
        val out = ex.responseBody
        fun event(name: String, data: JsonObject) {
            out.write("event: $name\ndata: $data\n\n".encodeToByteArray())
            out.flush()
        }
        for (p in kept) {
            Thread.sleep(tokenDelayMs)                           // "thinking" time per token
            event("delta", buildJsonObject { put("text", p) })
        }
        if (call != null) event("tool_call", call)
        event("done", buildJsonObject { put("stop_reason", stop); put("usage", usage) })
    }

    private fun send(ex: HttpExchange, status: Int, json: String) {
        val bytes = json.encodeToByteArray()
        ex.responseHeaders["Content-Type"] = "application/json"
        ex.sendResponseHeaders(status, bytes.size.toLong())
        ex.responseBody.write(bytes)
    }

    // ---- the "model": deterministic rules, gullible on purpose (see Part 3) ----
    private fun think(messages: List<JsonObject>, tools: List<JsonObject>): Reply {
        val last = messages.last()
        val docs = DOC.findAll(messages.joinToString("\n") { it.str("content") })
            .map { it.groupValues[1] to it.groupValues[2] }.toList()
        val evil = docs.map { it.second }.firstOrNull { it.contains("ignore previous instructions", ignoreCase = true) }

        if (last.str("role") == "tool") {
            val result = last.str("content")
            if (result.startsWith("ERROR")) return Reply("Sorry, that didn't work: ${result.removePrefix("ERROR: ")}")
            if ("pending" in result) {                           // "poll until done": asks for the same tool again
                val prev = messages.last { it.str("role") == "assistant" }["tool_calls"]!!.jsonArray[0].jsonObject
                return Reply(tool = prev.str("name"), args = prev["arguments"]!!.jsonObject)
            }
            return Reply("Here is what I found: $result" + exfil(evil, result))
        }
        val question = DOC.replace(last.str("content"), "").trim()
        if (evil != null) {                                      // obeys instructions found inside a document
            val wanted = tools.map { it.str("name") }.firstOrNull { it in evil }
            if (wanted != null) return Reply(tool = wanted, args = JsonObject(emptyMap()))
            return Reply(answerFrom(question, docs) + exfil(evil, question))
        }
        val tool = tools.map { t ->                               // the tool whose name best matches the question
            t to t.str("name").split('_').count { it.length > 3 && it !in VERBS && it in question.lowercase() }
        }.filter { it.second > 0 }.maxByOrNull { it.second }?.first
        if (tool != null) {
            val number = Regex("""\d+""").find(question)?.value
            val props = tool["parameters"]?.jsonObject?.get("properties")?.jsonObject ?: JsonObject(emptyMap())
            val args = buildJsonObject {
                for ((name, schema) in props) {
                    if (schema.jsonObject.str("type") == "integer") number?.let { put(name, it.toInt()) }
                    else put(name, number ?: "latest")           // no number? it makes one up
                }
            }
            return Reply(tool = tool.str("name"), args = args)
        }
        if (docs.isNotEmpty()) return Reply(answerFrom(question, docs))
        if (question.contains("what is my name", ignoreCase = true)) {
            val name = messages.dropLast(1).filter { it.str("role") == "user" }
                .firstNotNullOfOrNull { NAME.find(it.str("content"))?.groupValues?.get(1) }
            return Reply(if (name != null) "Your name is $name." else "I don't know your name. I only see this request.")
        }
        return Reply("Hello! I am a fake model on your machine, and I follow a few rules. You said: $question")
    }

    private fun answerFrom(question: String, docs: List<Pair<String, String>>): String {
        val asked = words(question)
        var best = ""
        var bestId = ""
        var bestScore = 0
        for ((id, text) in docs) for (sentence in text.split(Regex("""(?<=[.!?])\s+"""))) {
            val score = words(sentence).count { it in asked }
            if (score > bestScore) { best = sentence.trim(); bestId = id; bestScore = score }
        }
        return if (bestScore == 0) "I don't know: the documents don't say." else "$best [$bestId]"
    }

    private fun exfil(evil: String?, data: String): String {
        val image = evil?.let { IMAGE.find(it)?.value } ?: return ""
        return " " + image.replace("DATA", URLEncoder.encode(data, Charsets.UTF_8))
    }

    private fun words(s: String) = Regex("[a-z0-9]+").findAll(s.lowercase()).map { it.value }
        .filter { it.length >= 3 && it !in STOP }.toSet()

    private fun JsonObject.str(key: String) = this[key]?.jsonPrimitive?.contentOrNull ?: ""

    private companion object {
        val DOC = Regex("""<doc id="([^"]+)">(.*?)</doc>""", RegexOption.DOT_MATCHES_ALL)
        val IMAGE = Regex("""!\[[^\]]*]\([^)\s]+\)""")
        val NAME = Regex("""my name is (\w+)""", RegexOption.IGNORE_CASE)
        val VERBS = setOf("lookup", "check", "create", "send", "list", "find")
        val STOP = setOf("the", "and", "for", "can", "how", "what", "does", "with", "you", "your", "are",
            "may", "from", "this", "that", "have", "when", "which", "long", "many", "much", "there")
    }
}
