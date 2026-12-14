package ledger

import com.sun.net.httpserver.HttpExchange
import com.sun.net.httpserver.HttpServer
import kotlinx.serialization.SerializationException
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.URLDecoder
import java.util.concurrent.Executors

const val PROBLEMS = "https://ledger.example/problems/"

/** A request we refuse, carried up to one place that turns it into a problem+json response. */
class Problem(val status: Int, val code: String, detail: String, val field: String? = null) : RuntimeException(detail)

private fun invalid(field: String, detail: String) = Problem(400, "validation", detail, field)

@Serializable
data class ProblemBody(val type: String, val title: String, val status: Int, val detail: String, val field: String? = null)

/** The HTTP face of the ledger: routing, JSON in and out, and RFC 9457 problem responses. */
class Api(private val ledger: Ledger, port: Int) {
    private val pool = Executors.newVirtualThreadPerTaskExecutor()          // L28
    private val server = HttpServer.create(InetSocketAddress(InetAddress.getLoopbackAddress(), port), 0).apply {
        createContext("/") { exchange -> exchange.use { handle(it) } }
        executor = pool
    }

    val port: Int get() = server.address.port

    fun start() = server.start()

    fun stop() {
        server.stop(1)
        pool.close()
    }

    // ---- routing ----

    private fun handle(ex: HttpExchange) {
        try {
            route(ex)
        } catch (p: Problem) {
            problem(ex, p)
        } catch (e: SerializationException) {                 // what Json.parseToJsonElement throws
            problem(ex, Problem(400, "malformed-json", "the body is not valid JSON: ${e.message}"))
        } catch (e: Exception) {
            e.printStackTrace()
            problem(ex, Problem(500, "internal", e.toString()))
        }
    }

    private fun route(ex: HttpExchange) {
        val path = ex.requestURI.path
        val parts = path.split("/")                            // "/accounts/7" -> ["", "accounts", "7"]
        when {
            path == "/accounts" -> { allow(ex, "POST"); createAccount(ex) }
            path == "/transfers" -> if (ex.requestMethod == "GET") listTransfers(ex) else { allow(ex, "GET, POST"); transfer(ex) }
            path == "/audit" -> { allow(ex, "GET"); send(ex, 200, ledger.audit()) }
            path == "/health" -> { allow(ex, "GET"); send(ex, 200, ledger.health()) }
            parts.size == 3 && parts[1] == "accounts" -> {
                allow(ex, "GET")
                val account = parseId(parts[2])?.let { ledger.account(it) } ?: throw notFound(path)
                send(ex, 200, account)
            }
            else -> throw notFound(path)
        }
    }

    private fun allow(ex: HttpExchange, methods: String) {
        if (ex.requestMethod !in methods.split(", ")) {
            ex.responseHeaders["Allow"] = methods
            throw Problem(405, "method-not-allowed", "${ex.requestMethod} is not supported here")
        }
    }

    private fun notFound(path: String) = Problem(404, "not-found", "no resource at $path")

    // ---- handlers ----

    private fun createAccount(ex: HttpExchange) {
        val body = body(ex)
        val owner = body.text("owner", maxLength = 100, required = true)!!.trim()
        if (owner.isEmpty()) throw invalid("owner", "owner must not be blank")
        val currency = body.text("currency", maxLength = 3, required = true)!!
        if (!currency.matches(Regex("[A-Z]{3}"))) {
            throw invalid("currency", "currency must be three capital letters (ISO 4217), got '$currency'")
        }
        val opening = body.money("openingBalance", min = 0)
        val account = ledger.createAccount(NewAccount(owner, currency, opening))
        ex.responseHeaders["Location"] = "/accounts/${account.id}"
        send(ex, 201, account)
    }

    private fun transfer(ex: HttpExchange) {
        val key = ex.requestHeaders.getFirst("Idempotency-Key")
        if (key.isNullOrBlank() || key.length > 255) {
            throw Problem(400, "missing-idempotency-key", "POST /transfers needs an Idempotency-Key header of 1 to 255 characters")
        }
        val body = body(ex)
        val from = body.id("from")
        val to = body.id("to")
        if (from == to) throw invalid("to", "from and to must be different accounts")
        val amount = body.money("amount", min = 1)
        val memo = body.text("memo", maxLength = 140, required = false)

        when (val result = ledger.transfer(key, TransferRequest(from, to, amount, memo))) {
            is TransferResult.Done -> {
                if (result.replayed) ex.responseHeaders["Idempotent-Replayed"] = "true"
                send(ex, 201, result.transfer)
            }
            is TransferResult.InsufficientFunds -> throw Problem(409, "insufficient-funds",
                "account $from has ${result.balance} but the transfer needs $amount")
            is TransferResult.UnknownAccount -> throw Problem(422, "unknown-account", "there is no account ${result.id}", result.field)
            is TransferResult.CurrencyMismatch -> throw Problem(422, "currency-mismatch",
                "cannot move ${result.fromCurrency} into a ${result.toCurrency} account")
            TransferResult.KeyReused -> throw Problem(422, "idempotency-key-reused",
                "this Idempotency-Key was already used for a different transfer")
        }
    }

    private fun listTransfers(ex: HttpExchange) {
        val q = query(ex)
        val account = q["account"]?.let { positive("account", it) }
        val after = q["after"]?.let { positive("after", it) }
        val limit = q["limit"]?.let { raw ->
            parseId(raw)?.takeIf { it <= 100 }?.toInt() ?: throw invalid("limit", "limit must be 1 to 100, got '$raw'")
        } ?: 50
        val page = ledger.transfers(account, after, limit) ?: throw Problem(404, "not-found", "there is no account $account")
        send(ex, 200, page)
    }

    // ---- request parsing ----

    private fun body(ex: HttpExchange): JsonObject =
        Json.parseToJsonElement(ex.requestBody.readBytes().decodeToString()) as? JsonObject
            ?: throw Problem(400, "malformed-json", "the body must be a JSON object")

    /** The token of a JSON number, or null for strings, booleans, objects and arrays. */
    private fun JsonElement.numberToken(): String? = (this as? JsonPrimitive)?.takeIf { !it.isString && it != JsonNull }?.content

    /** Money is a JSON integer of minor units. 12.5, 1e3 and "100" are all refused: no doubles, ever. */
    private fun JsonObject.money(field: String, min: Long): Long {
        val n = this[field]
        if (n == null || n == JsonNull) throw invalid(field, "$field is required")
        val rule = "$field must be a whole number of minor units from $min to $MAX_AMOUNT, got $n"
        val token = n.numberToken()?.takeIf { it.matches(Regex("-?[0-9]+")) } ?: throw invalid(field, rule)
        val v = token.toLongOrNull() ?: throw invalid(field, rule)   // too big for a Long
        if (v !in min..MAX_AMOUNT) throw invalid(field, rule)
        return v
    }

    private fun JsonObject.id(field: String): Long {
        val n = this[field]
        if (n == null || n == JsonNull) throw invalid(field, "$field is required")
        return n.numberToken()?.takeIf { it.matches(Regex("[0-9]+")) }?.toLongOrNull()?.takeIf { it >= 1 }
            ?: throw invalid(field, "$field must be an account id (a positive integer), got $n")
    }

    private fun JsonObject.text(field: String, maxLength: Int, required: Boolean): String? {
        val n = this[field]
        if (n == null || n == JsonNull) {
            if (required) throw invalid(field, "$field is required")
            return null
        }
        val s = (n as? JsonPrimitive)?.takeIf { it.isString }?.content ?: throw invalid(field, "$field must be a string, got $n")
        if (s.length > maxLength) throw invalid(field, "$field must be at most $maxLength characters")
        return s
    }

    private fun query(ex: HttpExchange): Map<String, String> =
        ex.requestURI.rawQuery?.split("&")?.mapNotNull { pair ->
            val eq = pair.indexOf('=')
            if (eq <= 0) null
            else URLDecoder.decode(pair.take(eq), Charsets.UTF_8) to URLDecoder.decode(pair.drop(eq + 1), Charsets.UTF_8)
        }?.toMap() ?: emptyMap()

    private fun positive(name: String, raw: String): Long =
        parseId(raw) ?: throw invalid(name, "$name must be a positive integer, got '$raw'")

    /** A positive Long, or null for anything else ("abc", "0", "-3", "1.5"). */
    private fun parseId(s: String): Long? = s.takeIf { it.matches(Regex("[0-9]{1,18}")) }?.toLong()?.takeIf { it > 0 }

    // ---- responses ----

    private inline fun <reified T> send(ex: HttpExchange, status: Int, value: T) =
        write(ex, status, Json.encodeToString(value), "application/json")

    private fun problem(ex: HttpExchange, p: Problem) {
        val title = when (p.status) {
            400 -> "Bad Request"
            404 -> "Not Found"
            405 -> "Method Not Allowed"
            409 -> "Conflict"
            422 -> "Unprocessable Content"
            else -> "Internal Server Error"
        }
        val body = ProblemBody(PROBLEMS + p.code, title, p.status, p.message ?: "", p.field)
        write(ex, p.status, Json.encodeToString(body), "application/problem+json")
    }

    private fun write(ex: HttpExchange, status: Int, body: String, type: String) {
        val bytes = body.encodeToByteArray()
        ex.responseHeaders["Content-Type"] = type
        ex.sendResponseHeaders(status, bytes.size.toLong())
        ex.responseBody.use { it.write(bytes) }
    }
}
