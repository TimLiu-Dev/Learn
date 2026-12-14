import java.util.PriorityQueue

fun main() {
    val heap = PriorityQueue<Int>()                      // a min-heap
    for (score in listOf(5, 1, 9, 3, 7)) {
        heap.add(score)
        if (heap.size > 3) heap.poll()                   // drop the smallest: keep the best 3
    }
    val out = mutableListOf<Int>()
    while (heap.isNotEmpty()) out += heap.poll()
    println(out.joinToString(" "))
}
