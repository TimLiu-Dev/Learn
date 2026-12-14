data class Isbn(val digits: String)                    // a value object
class Member(val id: Long, var name: String)           // an entity, written naively

fun main() {
    val isbns = setOf(Isbn("9780441478125"), Isbn("9780441478125"))
    val members = setOf(Member(1, "Ada"), Member(1, "Ada"))
    println("${isbns.size} ${members.size}")
}
