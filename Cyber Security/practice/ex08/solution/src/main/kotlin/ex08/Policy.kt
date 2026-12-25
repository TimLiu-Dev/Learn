package ex08

enum class Action { READ, RENAME, DELETE, ADD_RECEIPT, APPROVE, EXPORT }

/** All rules in one place. Everything that is not clearly allowed is forbidden. */
object Policy {
    fun can(caller: Caller, action: Action, group: Group): Boolean {
        if (caller.company != group.company) return false
        val member = caller.id in group.members
        val admin = caller.role == Role.ADMIN
        return when (action) {
            Action.READ -> member || admin || caller.role == Role.SUPPORT
            Action.RENAME, Action.DELETE -> caller.id == group.owner || admin
            Action.ADD_RECEIPT -> member && !group.archived
            Action.APPROVE -> admin
            Action.EXPORT -> admin
        }
    }

    fun canEdit(caller: Caller, receipt: Receipt, group: Group): Boolean =
        can(caller, Action.ADD_RECEIPT, group) && receipt.author == caller.id && receipt.approvedBy == null
}
