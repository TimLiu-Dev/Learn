package ex08

/** No rules in here: every function asks [Policy]. */
class GroupService(groups: List<Group>, receipts: List<Receipt>) {
    private val groups = groups.associateBy { it.id }.toMutableMap()
    private val receipts = receipts.associateBy { it.id }.toMutableMap()

    fun readGroup(caller: Caller, id: Int): Group =
        groups[id]?.takeIf { Policy.can(caller, Action.READ, it) } ?: throw NotFound()

    fun search(caller: Caller, text: String): List<Group> =
        groups.values.filter { Policy.can(caller, Action.READ, it) && text.lowercase() in it.name.lowercase() }

    fun renameGroup(caller: Caller, id: Int, name: String): Group =
        groupFor(caller, id, Action.RENAME).copy(name = name).also { groups[id] = it }

    fun deleteGroup(caller: Caller, id: Int) {
        groupFor(caller, id, Action.DELETE)
        groups.remove(id)
    }

    fun readReceipt(caller: Caller, id: Int): Receipt {
        val receipt = receipts[id] ?: throw NotFound()
        readGroup(caller, receipt.groupId) // throws NotFound when the caller may not see it
        return receipt
    }

    /** [changes] is the JSON body of the request, for example {"shop": "Bakery"}. */
    fun editReceipt(caller: Caller, id: Int, changes: Map<String, Any?>): Receipt {
        val receipt = readReceipt(caller, id)
        if (!Policy.canEdit(caller, receipt, readGroup(caller, receipt.groupId))) throw Forbidden()
        return receipt.copy(
            shop = changes["shop"] as? String ?: receipt.shop,
            cents = (changes["cents"] as? Number)?.toLong() ?: receipt.cents,
        ).also { receipts[id] = it }
    }

    fun approveReceipt(caller: Caller, id: Int): Receipt {
        val receipt = readReceipt(caller, id)
        groupFor(caller, receipt.groupId, Action.APPROVE)
        if (receipt.author == caller.id) throw Forbidden() // four eyes
        return receipt.copy(approvedBy = caller.id).also { receipts[id] = it }
    }

    /** All receipts of the caller's company. */
    fun export(caller: Caller): List<Receipt> {
        if (caller.role != Role.ADMIN) throw Forbidden()
        return receipts.values.filter { receipt -> groups[receipt.groupId]?.let { Policy.can(caller, Action.EXPORT, it) } ?: false }
    }

    /** NotFound when the caller may not even see the group, Forbidden when only this action is not allowed. */
    private fun groupFor(caller: Caller, id: Int, action: Action): Group =
        readGroup(caller, id).also { if (!Policy.can(caller, action, it)) throw Forbidden() }
}
