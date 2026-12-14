import java.util.Random

// Pugh's skip list: a sorted linked list plus "express lanes", each node's height chosen by coin flips.
const val MAX_LEVEL = 16                                    // Pugh: enough for 2^16 keys with p = 1/2

class Node(val key: Int, height: Int) { val next = arrayOfNulls<Node>(height) }

class SkipList(private val rnd: Random) {
    private val head = Node(Int.MIN_VALUE, MAX_LEVEL)
    var level = 1                                           // lanes in use
    var steps = 0L                                          // search-path length, summed over searches

    private fun randomLevel(): Int {
        var lvl = 1
        while (rnd.nextBoolean() && lvl < MAX_LEVEL) lvl++  // heads: one lane higher
        return lvl
    }

    fun contains(key: Int): Boolean {
        var x = head
        for (i in level - 1 downTo 0) {                     // start in the top lane
            while (true) {
                val nx = x.next[i] ?: break
                if (nx.key >= key) break
                x = nx; steps++                             // move right
            }
            steps++                                         // drop down a lane
        }
        return x.next[0]?.key == key
    }

    fun insert(key: Int) {
        val update = arrayOfNulls<Node>(MAX_LEVEL)          // the last node before key, per lane
        var x = head
        for (i in level - 1 downTo 0) {
            while (true) { val nx = x.next[i] ?: break; if (nx.key >= key) break; x = nx }
            update[i] = x
        }
        if (x.next[0]?.key == key) return                   // already there
        val lvl = randomLevel()
        if (lvl > level) { for (i in level until lvl) update[i] = head; level = lvl }
        val node = Node(key, lvl)
        for (i in 0 until lvl) {                            // splice in, lane by lane
            node.next[i] = update[i]!!.next[i]
            update[i]!!.next[i] = node
        }
    }

    fun lanes(): List<List<Int>> = (level - 1 downTo 0).map { i ->
        generateSequence(head.next[i]) { it.next[i] }.map { it.key }.toList()
    }
}

fun main() {
    val small = SkipList(Random(5))
    for (k in 1..16) small.insert(k)                       // sorted inserts: L20's worst case for a plain BST
    println("lanes after inserting 1..16 in order:")
    for ((i, lane) in small.lanes().withIndex()) {
        val row = (1..16).joinToString("") { if (it in lane) "%3d".format(it) else "  ." }
        println("  L${small.level - i}$row")
    }

    println("n        avg search steps   2·lg n + 2")
    for (n in listOf(1_024, 4_096, 16_384, 65_536)) {
        val list = SkipList(Random(5))
        for (k in 0 until n) list.insert(k)
        for (k in 0 until n) check(list.contains(k))
        val lg = 31 - Integer.numberOfLeadingZeros(n)
        println("%-8d %16.1f   %10d".format(n, list.steps.toDouble() / n, 2 * lg + 2))
        if (n == 65_536) println("nodes per lane, bottom up: ${list.lanes().reversed().map { it.size }}")
    }
}
