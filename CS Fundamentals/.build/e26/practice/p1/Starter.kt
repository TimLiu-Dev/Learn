fun partitionFor(key: String, partitions: Int): Int =
    TODO("hash the key into 0 until partitions, negative hash codes included")

fun assign(partitions: Int, members: List<String>): Map<String, List<Int>> =
    TODO("round-robin over the members in sorted order")
