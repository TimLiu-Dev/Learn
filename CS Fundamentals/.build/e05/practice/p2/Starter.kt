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
        TODO("from head, top lane down: move right while next.key < key; then check next[0]")
    }

    fun insert(key: Int) {
        TODO("find update[i] per lane; skip duplicates; lvl = randomLevel(); new lanes start at head; splice")
    }

    fun keys(): List<Int> = generateSequence(head.next[0]) { it.next[0] }.map { it.key }.toList()

    fun laneSizes(): List<Int> = (0 until level).map { i -> generateSequence(head.next[i]) { it.next[i] }.count() }
}
