package ex08

enum class Role { MEMBER, ADMIN, SUPPORT }

/** The verified login. The server fills it from the token, so you can trust it. */
data class Caller(val id: Int, val role: Role, val company: String)

data class Group(val id: Int, val company: String, val name: String, val owner: Int, val members: Set<Int>, val archived: Boolean = false)
data class Receipt(val id: Int, val groupId: Int, val author: Int, val shop: String, val cents: Long, val approvedBy: Int? = null)

/** One error for "does not exist" and for "you may not know that it exists". */
class NotFound : RuntimeException()
/** The caller may see the object, but not do this. */
class Forbidden : RuntimeException()
