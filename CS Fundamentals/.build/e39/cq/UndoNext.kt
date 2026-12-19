data class R(val lsn: Int, val prev: Int, val undoNext: Int? = null)   // undoNext != null: a CLR

fun main() {
    // T1 wrote 1, 2, 3, then started rolling back: CLR 4 compensated record 3. Then the system crashed.
    val log = listOf(R(1, 0), R(2, 1), R(3, 2), R(4, 3, undoNext = 2))
    var next = 4
    val undone = mutableListOf<Int>()
    while (next != 0) {
        val r = log[next - 1]
        if (r.undoNext != null) next = r.undoNext
        else { undone += r.lsn; next = r.prev }
    }
    println(undone)
}
