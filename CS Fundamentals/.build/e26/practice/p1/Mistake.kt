// Math.abs looks safe, but Math.abs(Int.MIN_VALUE) is still negative.
fun partitionFor(key: String, partitions: Int): Int = Math.abs(key.hashCode()) % partitions

fun assign(partitions: Int, members: List<String>): Map<String, List<Int>> {
    val ms = members.sorted()
    return ms.associateWith { m -> (0 until partitions).filter { ms[it % ms.size] == m } }
}
