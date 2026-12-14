import java.util.Random

class Node(val key: Int, height: Int) { val next = arrayOfNulls<Node>(height) }

class SkipList(private val rnd: Random) {
    val maxLevel = 16
    val head = Node(Int.MIN_VALUE, maxLevel)
    var level = 1                                         // lanes in use: 0 until level

    fun randomLevel(): Int {
        var lvl = 1
        while (rnd.nextBoolean() && lvl < maxLevel) lvl++
        return lvl
    }

    fun contains(key: Int): Boolean {
        var x = head
        for (i in level - 1 downTo 0) {
            while (true) { val nx = x.next[i] ?: break; if (nx.key >= key) break; x = nx }
        }
        return x.next[0]?.key == key
    }

    // Splices into lane 0 only: every answer is right, but there are no express lanes.
    fun insert(key: Int) {
        var x = head
        while (true) { val nx = x.next[0] ?: break; if (nx.key >= key) break; x = nx }
        if (x.next[0]?.key == key) return
        val node = Node(key, randomLevel())
        node.next[0] = x.next[0]
        x.next[0] = node
    }

    fun keys(): List<Int> = generateSequence(head.next[0]) { it.next[0] }.map { it.key }.toList()

    fun laneSizes(): List<Int> = (0 until level).map { i -> generateSequence(head.next[i]) { it.next[i] }.count() }
}
