package ex10

import java.util.UUID

/** Header names are in small letters. */
data class Request(val method: String, val path: String, val headers: Map<String, String> = emptyMap(), val form: Map<String, String> = emptyMap())
data class Response(val status: Int, val body: String = "", val headers: List<Pair<String, String>> = emptyList())
data class Comment(val author: String, val text: String, val link: String)

const val OWN_ORIGIN = "http://127.0.0.1:8099"
const val PARTNER_ORIGIN = "https://partner.splitsafe.test" // may read /api/me

class WebApp {
    private val sessions = mutableMapOf<String, String>()
    private val balance = mutableMapOf("ana" to 10_000, "ben" to 2_000)
    private val comments = mutableListOf(Comment("ben", "Thanks for dinner, <b>best</b> pizza!", "https://pizza.example"))

    fun handle(request: Request): Response {
        val session = Regex("session=([^;]+)").find(request.headers["cookie"].orEmpty())?.groupValues?.get(1)
        if (request.method == "POST" && request.headers["origin"] != OWN_ORIGIN) return Response(403) // no other site may start changes
        if (request.path == "/login" && request.method == "POST") return login(request)
        val user = sessions[session] ?: return html(LOGIN_FORM)
        return when (request.method + " " + request.path) {
            "GET /" -> html(page(user))
            "POST /comments" -> { comments += Comment(user, request.form["text"].orEmpty(), request.form["link"].orEmpty()); redirect() }
            "POST /pay" -> { pay(user, request.form["to"].orEmpty(), request.form["cents"]?.toIntOrNull() ?: 0); redirect() }
            "GET /api/me" -> Response(200, """{"user":"$user","cents":${balance[user]}}""", corsHeaders(request) + ("Content-Type" to "application/json"))
            else -> Response(404)
        }
    }

    private fun login(request: Request): Response {
        val user = request.form["user"].orEmpty()
        if (user !in balance || request.form["password"] != "$user-demo") return html(LOGIN_FORM)
        val id = UUID.randomUUID().toString().also { sessions[it] = user }
        // The partner's website uses /api/me with its own login. Our session cookie stays with us.
        return Response(303, headers = listOf("Location" to "/", "Set-Cookie" to "session=$id; Path=/; HttpOnly; Secure; SameSite=Lax"))
    }

    private fun pay(from: String, to: String, cents: Int) {
        if (cents <= 0 || cents > balance.getValue(from)) return
        balance[from] = balance.getValue(from) - cents
        balance[to] = (balance[to] ?: 0) + cents
    }

    private fun corsHeaders(request: Request): List<Pair<String, String>> {
        val origin = request.headers["origin"] ?: return emptyList()
        if (origin != PARTNER_ORIGIN) return listOf("Vary" to "Origin")
        return listOf("Access-Control-Allow-Origin" to origin, "Access-Control-Allow-Credentials" to "true", "Vary" to "Origin")
    }

    private fun page(user: String) = """
        <h1>SplitSafe</h1>
        <p>Hello $user. Your balance: <b id="balance">${balance[user]}</b> cents</p>
        <h2>Comments</h2>
        ${comments.joinToString("\n") { """<p title="${escape(it.author)}">${escape(it.text)} <a href="${escape(safeLink(it.link))}">Shop</a></p>""" }}
        <form action="/comments" method="POST">
          <input name="text" placeholder="Comment"> <input name="link" placeholder="https://..."> <button>Send</button>
        </form>
        <h2>Pay</h2>
        <form action="/pay" method="POST"><input name="to" value="ben"> <input name="cents" value="100"> <button>Pay</button></form>
    """.trimIndent()

    private fun redirect() = Response(303, headers = listOf("Location" to "/"))

    private fun html(body: String) = Response(200, "<!DOCTYPE html><title>SplitSafe</title><body>$body", listOf(
        "Content-Type" to "text/html; charset=utf-8",
        "Content-Security-Policy" to "default-src 'self'; object-src 'none'; base-uri 'none'; frame-ancestors 'none'",
        "X-Content-Type-Options" to "nosniff",
    ))

    private fun safeLink(link: String) = if (link.startsWith("https://")) link else "#"

    private fun escape(text: String) = text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;").replace("'", "&#39;")

    private companion object {
        const val LOGIN_FORM = """<h1>SplitSafe</h1><form action="/login" method="POST"><input name="user"> <input name="password" type="password"> <button>Log in</button></form>"""
    }
}
