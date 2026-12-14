// Where does byte N of a file live? 12 direct pointers, then single, double and triple indirect blocks.
const val BLOCK = 4096L
const val PTRS = BLOCK / 4            // 4-byte block addresses: 1024 pointers fit in one block
const val DIRECT = 12L

// The pointer path to the block holding this byte, and the disk reads needed (inode already in memory).
fun locate(offset: Long): Pair<String, Int> {
    var n = offset / BLOCK                                    // file block number
    if (n < DIRECT) return "direct[$n]" to 1
    n -= DIRECT
    if (n < PTRS) return "single[$n]" to 2
    n -= PTRS
    if (n < PTRS * PTRS) return "double[${n / PTRS}][${n % PTRS}]" to 3
    n -= PTRS * PTRS
    return "triple[${n / (PTRS * PTRS)}][${n / PTRS % PTRS}][${n % PTRS}]" to 4
}

fun main() {
    for (offset in listOf(0L, 40_000, 100_000, 5_000_000, 1_000_000_000, 100_000_000_000)) {
        val (path, reads) = locate(offset)
        println("byte %,15d -> %-20s disk reads: %d".format(offset, path, reads))
    }
    var blocks = 0L
    for ((name, add) in listOf("direct" to DIRECT, "+ single" to PTRS, "+ double" to PTRS * PTRS, "+ triple" to PTRS * PTRS * PTRS)) {
        blocks += add
        println("%-9s max file %,21d bytes".format(name, blocks * BLOCK))
    }
}
