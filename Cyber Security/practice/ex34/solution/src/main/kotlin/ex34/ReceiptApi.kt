package ex34

class ReceiptApi(private val groups: Groups, private val receipts: Receipts) {

    fun list(groupId: Long, caller: Caller): List<Receipt> =
        receipts.ofGroup(Membership.require(groupId, caller, groups))

    fun export(groupId: Long, caller: Caller): String =
        list(groupId, caller).joinToString("\n") { "${it.shop};${it.cents}" }

    fun total(groupId: Long, caller: Caller): Long =
        list(groupId, caller).sumOf { it.cents }
}
