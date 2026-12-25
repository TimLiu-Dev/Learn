package ex34

class NotFound : RuntimeException("404")

data class Caller(val id: Long)
data class Receipt(val groupId: Long, val shop: String, val cents: Long)

fun interface Groups {
    fun isMember(groupId: Long, userId: Long): Boolean
}

/** Proof that the check was made. Not a data class, because copy() could change the group afterwards. */
class Membership private constructor(val groupId: Long, val userId: Long) {
    companion object {
        fun require(groupId: Long, caller: Caller, groups: Groups): Membership {
            if (!groups.isMember(groupId, caller.id)) throw NotFound()
            return Membership(groupId, caller.id)
        }
    }
}

/** Gives out receipts only for a proof. Whoever forgets the check cannot compile. */
class Receipts(private val all: List<Receipt>) {
    fun ofGroup(membership: Membership): List<Receipt> = all.filter { it.groupId == membership.groupId }
}
