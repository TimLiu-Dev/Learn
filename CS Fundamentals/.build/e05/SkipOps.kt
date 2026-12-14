import java.util.Random
import java.util.concurrent.ConcurrentSkipListSet

// remove and ceiling for the skip list, checked against the JDK's own skip list.
class SkipSet(private val rnd: Random) {
    private class Node(val key: Int, height: Int) { val next = arrayOfNulls<Node>(height) }
    private val maxLevel = 16
    private val head = Node(Int.MIN_VALUE, maxLevel)
    private var level = 1

    // The last node before key in every lane: what insert and remove both need.
    private fun before(key: Int): Array<Node> {
        val update = Array(maxLevel) { head }
        var x = head
        for (i in level - 1 downTo 0) {
            while (true) { val nx = x.next[i] ?: break; if (nx.key >= key) break; x = nx }
            update[i] = x
        }
        return update
    }

    fun add(key: Int): Boolean {
        val update = before(key)
        if (update[0].next[0]?.key == key) return false
        var lvl = 1
        while (rnd.nextBoolean() && lvl < maxLevel) lvl++
        if (lvl > level) level = lvl                        // update[] already holds head up there
        val node = Node(key, lvl)
        for (i in 0 until lvl) { node.next[i] = update[i].next[i]; update[i].next[i] = node }
        return true
    }

    fun remove(key: Int): Boolean {
        val update = before(key)
        val x = update[0].next[0]
        if (x == null || x.key != key) return false
        for (i in x.next.indices) update[i].next[i] = x.next[i]   // unlink from every lane it's in
        while (level > 1 && head.next[level - 1] == null) level--  // drop empty top lanes
        return true
    }

    fun ceiling(key: Int): Int? = before(key)[0].next[0]?.key    // smallest key >= key
}

fun main() {
    val rnd = Random(5)
    val mine = SkipSet(rnd)
    val jdk = ConcurrentSkipListSet<Int>()
    var mismatches = 0
    repeat(100_000) {
        val k = rnd.nextInt(1_000)
        val (a, b) = when (rnd.nextInt(3)) {
            0 -> mine.add(k) to jdk.add(k)
            1 -> mine.remove(k) to jdk.remove(k)
            else -> mine.ceiling(k) to jdk.ceiling(k)
        }
        if (a != b) mismatches++
    }
    println("100000 random add/remove/ceiling calls, mismatches with ConcurrentSkipListSet: $mismatches")
    println("size ${jdk.size}, first ${jdk.first()}, ceiling(500) = ${mine.ceiling(500)} and ${jdk.ceiling(500)}")
}
