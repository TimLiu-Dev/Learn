package ex34

/** Three functions from three teams. Two of them forgot something. */
class ReceiptApi(private val groups: Groups, private val receipts: Receipts) {

    fun list(groupId: Long, caller: Caller): List<Receipt> {
        if (!groups.isMember(groupId, caller.id)) throw NotFound()
        return receipts.ofGroup(groupId)
    }

    fun export(groupId: Long, caller: Caller): String =
        receipts.ofGroup(groupId).joinToString("\n") { "${it.shop};${it.cents}" }

    fun total(groupId: Long, caller: Caller): Long =
        receipts.ofGroup(groupId).sumOf { it.cents }
}
