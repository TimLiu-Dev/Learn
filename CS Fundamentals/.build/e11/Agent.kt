import kotlinx.serialization.json.*
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.time.Duration

// Part 2: the tool-calling loop. The model asks, YOUR code checks and runs the tool, you send the result back.
val http: HttpClient = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build()

fun tool(name: String, description: String) = buildJsonObject {
    put("name", name)
    put("description", description)
    putJsonObject("parameters") {                                  // JSON Schema for the arguments
        put("type", "object")
        putJsonObject("properties") { putJsonObject("order_id") { put("type", "string"); put("description", "digits only") } }
        putJsonArray("required") { add("order_id") }
    }
}

val TOOLS = JsonArray(listOf(
    tool("lookup_order", "Read the status of one order."),
    tool("cancel_order", "Cancel an order and refund it."),
    tool("track_parcel", "Ask the carrier where the parcel is.")))

val orders = mapOf("42" to "shipped on 2026-12-01", "7" to "handed to the carrier")
val cancelled = mutableSetOf<String>()

// Never trust the arguments: they are text the model generated.
fun execute(name: String, args: JsonObject): String {
    if (TOOLS.none { it.jsonObject["name"]!!.jsonPrimitive.content == name }) return "ERROR: unknown tool $name"
    val id = (args["order_id"] as? JsonPrimitive)?.takeIf { it.isString }?.content
        ?: return "ERROR: order_id must be a string"
    if (!id.matches(Regex("\\d{1,9}"))) return "ERROR: order_id must be digits, got '$id'"
    val status = orders[id] ?: return "ERROR: no order $id"
    return when (name) {
        "lookup_order" -> "order $id: $status"
        "cancel_order" -> if (cancelled.add(id)) "order $id cancelled, 30.00 refunded"   // idempotent: keyed by order id
                          else "order $id was already cancelled, nothing refunded"
        "track_parcel" -> "order $id: pending"
        else -> error("unreachable: $name")
    }
}

fun ask(url: String, messages: List<JsonObject>): JsonObject {
    val body = buildJsonObject {
        put("model", "fake-1"); put("max_tokens", 200)
        put("messages", JsonArray(messages)); put("tools", TOOLS)
    }
    val req = HttpRequest.newBuilder(URI(url)).header("Content-Type", "application/json")
        .timeout(Duration.ofSeconds(60)).POST(HttpRequest.BodyPublishers.ofString(body.toString())).build()
    return Json.parseToJsonElement(http.send(req, HttpResponse.BodyHandlers.ofString()).body()).jsonObject
}

fun runAgent(url: String, question: String, maxSteps: Int = 4): String {
    println("Q: $question")
    val messages = mutableListOf(
        buildJsonObject { put("role", "system"); put("content", "You are a shop assistant. Use the tools.") },
        buildJsonObject { put("role", "user"); put("content", question) })
    var tokens = 0
    repeat(maxSteps) { step ->
        val reply = ask(url, messages)
        tokens += reply["usage"]!!.jsonObject.values.sumOf { it.jsonPrimitive.int }
        val message = reply["message"]!!.jsonObject
        val calls = message["tool_calls"]?.jsonArray
            ?: return "A: ${message["content"]!!.jsonPrimitive.content}  (${step + 1} model calls, $tokens tokens)"
        messages += message                                      // the assistant's tool request goes back too
        for (c in calls.map { it.jsonObject }) {
            val name = c["name"]!!.jsonPrimitive.content
            val result = execute(name, c["arguments"]!!.jsonObject)
            println("   tool $name ${c["arguments"]} -> $result")
            messages += buildJsonObject {
                put("role", "tool"); put("tool_call_id", c["id"]!!); put("name", name); put("content", result)
            }
        }
    }
    return "A: (stopped: no answer after $maxSteps model calls, $tokens tokens)"
}

fun main() {
    FakeLlm().use { llm ->
        for (q in listOf("Where is order 42?", "Where is my order?", "Cancel order 42, please.",
                         "Cancel order 42, please.", "Track the parcel for order 7.")) {
            println(runAgent(llm.url, q))
        }
    }
}
