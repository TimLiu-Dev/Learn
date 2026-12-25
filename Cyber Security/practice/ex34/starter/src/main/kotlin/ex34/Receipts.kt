package ex34

class NotFound : RuntimeException("404")

data class Caller(val id: Long)
data class Receipt(val groupId: Long, val shop: String, val cents: Long)

fun interface Groups {
    fun isMember(groupId: Long, userId: Long): Boolean
}

/** Gives out the receipts of a group. Every caller has to remember the check. This is the problem. */
class Receipts(private val all: List<Receipt>) {
    fun ofGroup(groupId: Long): List<Receipt> = all.filter { it.groupId == groupId }
}
