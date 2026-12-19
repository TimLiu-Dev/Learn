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
    for (op in ops) {
        val error: String? = when (op) {
            is Let -> null
            is EndBorrow -> { borrows.remove(op.ref); null }
            else -> TODO("Move, Borrow, BorrowMut and Use: return an error message or null")
        }
        if (error != null) return error
    }
    return "ok"
}
