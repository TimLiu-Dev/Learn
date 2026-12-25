package ex02

import java.security.SecureRandom

data class Request(
    val method: String,
    val path: String,
    val cookies: Map<String, String> = emptyMap(),
    val form: Map<String, String> = emptyMap(),
)

data class Response(val status: Int, val body: String = "", val setCookies: List<String> = emptyList())

data class User(val id: String, val password: String, val role: String)

data class Debt(val id: Int, val debtor: String, val creditor: String, val cents: Int, var settled: Boolean = false) {
    fun toJson() = """{"id":$id,"from":"$debtor","to":"$creditor","cents":$cents,"settled":$settled}"""
}

class PaymentApi {
    // Plain passwords only because this is a toy. Lesson 4 shows how to store them.
    private val users = listOf(User("ana", "ana-demo", "user"), User("ben", "ben-demo", "user"), User("sam", "sam-demo", "support"))
    private val sessions = mutableMapOf<String, User>()
    private val debts = listOf(Debt(7, "ana", "ben", 4500), Debt(8, "cleo", "ben", 900))

    fun handle(request: Request): Response {
        if (request.method == "POST" && request.path == "/login") return login(request)
        val user = sessions[request.cookies["session"]] ?: return Response(401)
        return when (request.method to request.path) {
            "GET" to "/debts" -> Response(200, json(debts.filter { it.debtor == user.id }))
            "POST" to "/payments" -> pay(request, user)
            "GET" to "/support/debts" -> supportDebts(user)
            else -> Response(404)
        }
    }

    private fun login(request: Request): Response {
        val user = users.find { it.id == request.form["user"] && it.password == request.form["password"] } ?: return Response(401)
        val session = ByteArray(16).also { SecureRandom().nextBytes(it) }.joinToString("") { "%02x".format(it) }
        sessions[session] = user
        return Response(200, """{"user":"${user.id}"}""", listOf("session=$session; Path=/; HttpOnly; Secure; SameSite=Lax; Max-Age=28800"))
    }

    private fun pay(request: Request, user: User): Response {
        val debt = debts.find { it.id == request.form["debtId"]?.toIntOrNull() && it.debtor == user.id } ?: return Response(404)
        // The app may show an amount, but only the server's amount counts. A different one means a bug or an attack.
        val shown = request.form["amountCents"]
        if (shown != null && shown.toIntOrNull() != debt.cents) return Response(400)
        debt.settled = true
        return Response(200, """{"debtId":${debt.id},"settled":true,"chargedCents":${debt.cents}}""")
    }

    private fun supportDebts(user: User): Response =
        if (user.role == "support") Response(200, json(debts)) else Response(403)

    private fun json(list: List<Debt>) = list.joinToString(",", "[", "]") { it.toJson() }
}
