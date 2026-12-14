// floorMod is never negative for a positive divisor, unlike % (and unlike Math.abs(Int.MIN_VALUE)).
fun partitionFor(key: String, partitions: Int): Int = Math.floorMod(key.hashCode(), partitions)

fun assign(partitions: Int, members: List<String>): Map<String, List<Int>> {
    val ms = members.sorted()
    return ms.associateWith { m -> (0 until partitions).filter { ms[it % ms.size] == m } }
}
