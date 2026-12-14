// Appending one block to a file means three writes: the data block Db, the inode I and the bitmap B.
// Crash at every possible moment, recover, and check what the disk says.
data class Disk(val db: Boolean = false, val inode: Boolean = false, val bitmap: Boolean = false,
                val journal: Set<String> = emptySet())

fun write(d: Disk, w: String): Disk = when (w) {
    "Db" -> d.copy(db = true)
    "I" -> d.copy(inode = true)
    "B" -> d.copy(bitmap = true)
    else -> d.copy(journal = d.journal + w)              // "J:..." blocks go to the journal
}

fun recover(d: Disk): Disk {                             // replay only a committed transaction
    if ("J:TxE" !in d.journal) return d.copy(journal = emptySet())
    var r = d
    if ("J:Db" in d.journal) r = r.copy(db = true)
    if ("J:I" in d.journal) r = r.copy(inode = true)
    if ("J:B" in d.journal) r = r.copy(bitmap = true)
    return r.copy(journal = emptySet())
}

fun verdict(d: Disk): String = when {
    d.inode && d.bitmap && d.db -> "ok: new data"
    !d.inode && !d.bitmap -> "ok: as if the write never happened"
    d.inode && !d.bitmap -> "INCONSISTENT: inode points to a block the bitmap calls free" +
        if (d.db) "" else ", and it holds garbage"
    !d.inode && d.bitmap -> "INCONSISTENT: space leak, block allocated but unused"
    else -> "consistent metadata, but the file now reads GARBAGE"
}

// Every disk state a crash can leave: all earlier steps finished, any subset of the current step's writes.
fun crashStates(steps: List<List<String>>): Set<Disk> {
    val states = mutableSetOf<Disk>()
    var done = Disk()
    for (step in steps) {
        for (mask in 0 until (1 shl step.size)) {
            states += step.filterIndexed { i, _ -> mask shr i and 1 == 1 }.fold(done, ::write)
        }
        done = step.fold(done, ::write)                  // "wait for these writes to complete"
    }
    return states + done
}

fun main() {
    println("no journal, all three writes in flight at once:")
    crashStates(listOf(listOf("Db", "I", "B"))).map { verdict(recover(it)) }
        .groupingBy { it }.eachCount().forEach { (v, n) -> println("  $n x $v") }

    val modes = mapOf(
        "data journaling" to listOf(listOf("J:TxB", "J:I", "J:B", "J:Db"), listOf("J:TxE"), listOf("I", "B", "Db")),
        "ordered (metadata) journaling" to listOf(listOf("Db", "J:TxB", "J:I", "J:B"), listOf("J:TxE"), listOf("I", "B")),
        "BUG: data written with the commit" to listOf(listOf("J:TxB", "J:I", "J:B"), listOf("Db", "J:TxE"), listOf("I", "B")))
    for ((name, steps) in modes) {
        val outcomes = crashStates(steps).map { verdict(recover(it)) }.groupingBy { it }.eachCount()
        println("$name, ${steps.flatten().size} block writes:")
        outcomes.forEach { (v, n) -> println("  $n x $v") }
    }
}
