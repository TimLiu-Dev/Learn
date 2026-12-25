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
        if (request.path == "/login" && request.method == "POST") return login(request)
        val user = sessions[session] ?: return html(LOGIN_FORM)
        return when (request.path) {
            "/" -> html(page(user))
            "/comments" -> { comments += Comment(user, request.form["text"].orEmpty(), request.form["link"].orEmpty()); redirect() }
            "/pay" -> { pay(user, request.form["to"].orEmpty(), request.form["cents"]?.toIntOrNull() ?: 0); redirect() }
            "/api/me" -> Response(200, """{"user":"$user","cents":${balance[user]}}""", corsHeaders(request) + ("Content-Type" to "application/json"))
            else -> Response(404)
        }
    }

    private fun login(request: Request): Response {
        val user = request.form["user"].orEmpty()
        if (user !in balance || request.form["password"] != "$user-demo") return html(LOGIN_FORM)
        val id = UUID.randomUUID().toString().also { sessions[it] = user }
        // SameSite=None, because the login did not work inside the partner's website.
        return Response(303, headers = listOf("Location" to "/", "Set-Cookie" to "session=$id; Path=/; Secure; SameSite=None"))
    }

    private fun pay(from: String, to: String, cents: Int) {
        if (cents <= 0 || cents > balance.getValue(from)) return
        balance[from] = balance.getValue(from) - cents
        balance[to] = (balance[to] ?: 0) + cents
    }

    private fun corsHeaders(request: Request): List<Pair<String, String>> {
        val origin = request.headers["origin"] ?: return emptyList()
        return listOf("Access-Control-Allow-Origin" to origin, "Access-Control-Allow-Credentials" to "true")
    }

    private fun page(user: String) = """
        <h1>SplitSafe</h1>
        <p>Hello $user. Your balance: <b id="balance">${balance[user]}</b> cents</p>
        <h2>Comments</h2>
        ${comments.joinToString("\n") { """<p title="${it.author}">${it.text} <a href="${it.link}">Shop</a></p>""" }}
        <form action="/comments" method="POST">
          <input name="text" placeholder="Comment"> <input name="link" placeholder="https://..."> <button>Send</button>
        </form>
        <h2>Pay</h2>
        <form action="/pay" method="POST"><input name="to" value="ben"> <input name="cents" value="100"> <button>Pay</button></form>
    """.trimIndent()

    private fun redirect() = Response(303, headers = listOf("Location" to "/"))

    private fun html(body: String) = Response(200, "<!DOCTYPE html><title>SplitSafe</title><body>$body", listOf("Content-Type" to "text/html; charset=utf-8"))

    private companion object {
        const val LOGIN_FORM = """<h1>SplitSafe</h1><form action="/login" method="POST"><input name="user"> <input name="password" type="password"> <button>Log in</button></form>"""
    }
}
