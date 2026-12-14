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
        return x.next[0]?.key == key                     // x is the last node before key
    }

    fun insert(key: Int) {
        val update = arrayOfNulls<Node>(maxLevel)
        var x = head
        for (i in level - 1 downTo 0) {
            while (true) { val nx = x.next[i] ?: break; if (nx.key >= key) break; x = nx }
            update[i] = x                                // the last node before key in lane i
        }
        if (x.next[0]?.key == key) return                // already there
        val lvl = randomLevel()
        if (lvl > level) { for (i in level until lvl) update[i] = head; level = lvl }
        val node = Node(key, lvl)
        for (i in 0 until lvl) { node.next[i] = update[i]!!.next[i]; update[i]!!.next[i] = node }
    }

    fun keys(): List<Int> = generateSequence(head.next[0]) { it.next[0] }.map { it.key }.toList()

    fun laneSizes(): List<Int> = (0 until level).map { i -> generateSequence(head.next[i]) { it.next[i] }.count() }
}
