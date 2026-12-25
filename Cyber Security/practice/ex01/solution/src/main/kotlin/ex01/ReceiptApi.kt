package ex01

data class Request(
    val method: String,
    val path: String,
    val token: String? = null,
    val query: Map<String, String> = emptyMap(),
)

data class Response(val status: Int, val body: String = "")

data class Receipt(val id: Long, val ownerId: String, val shop: String, val cents: Int) {
    fun toJson() = """{"id":$id,"ownerId":"$ownerId","shop":"$shop","cents":$cents}"""
}

/** The SplitSafe receipts API. Every endpoint uses the caller's identity from the token, and nothing else. */
class ReceiptApi {
    private val userByToken = mapOf("token-ana" to "ana", "token-ben" to "ben", "token-cleo" to "cleo")

    private val receipts = mutableListOf(
        Receipt(1001, "ana", "Corner Bakery", 1240),
        Receipt(1002, "ben", "Dr. Weber, dentist", 18000),
        Receipt(1003, "ana", "City Trains", 4900),
        Receipt(1004, "cleo", "City Pharmacy", 2315),
    )

    fun handle(request: Request): Response {
        val user = userByToken[request.token] ?: return Response(401)
        val parts = request.path.trim('/').split("/")
        if (parts.first() != "receipts" || parts.size > 2) return Response(404)
        if (parts.size == 1) {
            return if (request.method == "GET") list(user) else Response(405)
        }
        val id = parts[1].toLongOrNull() ?: return Response(404)
        return when (request.method) {
            "GET" -> read(id, user)
            "DELETE" -> delete(id, user)
            else -> Response(405)
        }
    }

    // Bug 2 was here: ?owner=ben let the caller choose whose receipts to list.
    private fun list(user: String): Response {
        return Response(200, receipts.filter { it.ownerId == user }.joinToString(",", "[", "]") { it.toJson() })
    }

    // Bug 1 was here: the lookup ignored who is asking.
    private fun read(id: Long, user: String): Response {
        val receipt = receipts.find { it.id == id && it.ownerId == user } ?: return Response(404)
        return Response(200, receipt.toJson())
    }

    private fun delete(id: Long, user: String): Response {
        val receipt = receipts.find { it.id == id && it.ownerId == user } ?: return Response(404)
        receipts.remove(receipt)
        return Response(204)
    }
}
