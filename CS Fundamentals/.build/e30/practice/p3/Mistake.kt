sealed interface Op
data class Let(val name: String) : Op                       // let a = String::from(...)
data class Move(val from: String, val to: String) : Op      // let to = from
data class Borrow(val ref: String, val of: String) : Op     // let ref = &of
data class BorrowMut(val ref: String, val of: String) : Op  // let ref = &mut of
data class Use(val name: String) : Op                       // read an owner, or through a reference
data class EndBorrow(val ref: String) : Op                  // ref is never used again

class Active(val owner: String, val mutable: Boolean)

fun check(ops: List<Op>): String {
    val moved = mutableSetOf<String>()             // owners whose value has moved away
    val borrows = mutableMapOf<String, Active>()   // active references: ref -> what it borrows

    fun borrowed(a: String) = borrows.values.any { it.owner == a }
    fun mutBorrowed(a: String) = borrows.values.any { it.owner == a && it.mutable }

    for (op in ops) {
        val error: String? = when (op) {
            is Let -> null
            is EndBorrow -> { borrows.remove(op.ref); null }
            is Move -> when {
                op.from in moved -> "use of moved value: ${op.from}"
                borrowed(op.from) -> "cannot move out of ${op.from} because it is borrowed"
                else -> { moved += op.from; null }
            }
            is Borrow -> when {
                op.of in moved -> "use of moved value: ${op.of}"
                mutBorrowed(op.of) -> "cannot borrow ${op.of} as immutable because it is also borrowed as mutable"
                else -> { borrows[op.ref] = Active(op.of, mutable = false); null }
            }
            is BorrowMut -> when {
                op.of in moved -> "use of moved value: ${op.of}"
                mutBorrowed(op.of) -> "cannot borrow ${op.of} as mutable because it is already borrowed"   // Mistake: ignores shared borrows
                else -> { borrows[op.ref] = Active(op.of, mutable = true); null }
            }
            is Use -> when {
                op.name in borrows -> null                  // using a live reference is fine
                op.name in moved -> "use of moved value: ${op.name}"
                mutBorrowed(op.name) -> "cannot use ${op.name} because it is mutably borrowed"
                else -> null
            }
        }
        if (error != null) return error
    }
    return "ok"
}
