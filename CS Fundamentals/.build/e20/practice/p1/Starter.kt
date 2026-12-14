interface Operator {
    fun open()
    fun next(): Int?          // one row, or null when there are no more
    fun close()
}

// Given: a scan over a list that counts how many rows were pulled from it.
class ListScan(private val rows: List<Int>) : Operator {
    private var i = 0
    var pulled = 0
    var closed = false
    override fun open() { i = 0; closed = false }
    override fun next(): Int? = if (i < rows.size) { pulled++; rows[i++] } else null
    override fun close() { closed = true }
}

class Filter(private val child: Operator, private val keep: (Int) -> Boolean) : Operator {
    override fun open() = child.open()
    override fun next(): Int? = TODO("pull from child until a row passes keep; null when the child is empty")
    override fun close() = child.close()
}

class Limit(private val child: Operator, private val n: Int) : Operator {
    override fun open() { TODO("open the child and reset your count") }
    override fun next(): Int? = TODO("at most n rows; once n are out, return null without pulling")
    override fun close() = child.close()
}

// Given: drive any plan from the top, like a database's executor.
fun collect(op: Operator): List<Int> {
    op.open()
    val out = mutableListOf<Int>()
    while (true) out += op.next() ?: break
    op.close()
    return out
}
