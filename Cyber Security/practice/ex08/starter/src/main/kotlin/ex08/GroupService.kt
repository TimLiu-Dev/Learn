package ex08

/** Every function was written by a different person. */
class GroupService(groups: List<Group>, receipts: List<Receipt>) {
    private val groups = groups.associateBy { it.id }.toMutableMap()
    private val receipts = receipts.associateBy { it.id }.toMutableMap()

    fun readGroup(caller: Caller, id: Int): Group {
        val group = groups[id] ?: throw NotFound()
        if (caller.id !in group.members && caller.role == Role.MEMBER) throw NotFound()
        return group
    }

    fun search(caller: Caller, text: String): List<Group> =
        groups.values.filter { text.lowercase() in it.name.lowercase() }

    fun renameGroup(caller: Caller, id: Int, name: String): Group {
        val group = readGroup(caller, id)
        return group.copy(name = name).also { groups[id] = it }
    }

    fun deleteGroup(caller: Caller, id: Int) {
        if (caller.role == Role.MEMBER) throw Forbidden()
        groups.remove(id) ?: throw NotFound()
    }

    fun readReceipt(caller: Caller, id: Int): Receipt = receipts[id] ?: throw NotFound()

    /** [changes] is the JSON body of the request, for example {"shop": "Bakery"}. */
    fun editReceipt(caller: Caller, id: Int, changes: Map<String, Any?>): Receipt {
        val receipt = receipts[id] ?: throw NotFound()
        if (receipt.author != caller.id) throw Forbidden()
        return receipt.copy(
            shop = changes["shop"] as? String ?: receipt.shop,
            cents = (changes["cents"] as? Number)?.toLong() ?: receipt.cents,
            groupId = changes["groupId"] as? Int ?: receipt.groupId,
            approvedBy = changes["approvedBy"] as? Int ?: receipt.approvedBy,
        ).also { receipts[id] = it }
    }

    fun approveReceipt(caller: Caller, id: Int): Receipt {
        val receipt = readReceipt(caller, id)
        if (caller.role != Role.ADMIN) throw Forbidden()
        return receipt.copy(approvedBy = caller.id).also { receipts[id] = it }
    }

    private val exportCache = mutableMapOf<String, List<Receipt>>()

    /** All receipts of the caller's company. */
    fun export(caller: Caller): List<Receipt> = exportCache.getOrPut("export-${caller.role}") {
        receipts.values.filter { groups[it.groupId]?.company == caller.company }
    }
}
