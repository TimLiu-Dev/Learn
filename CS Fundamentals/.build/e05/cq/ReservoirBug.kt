import java.util.Random

fun main() {
    val rnd = Random(5)
    var keptA = 0
    repeat(1000) {
        val sample = mutableListOf<String>()
        for ((i, item) in listOf("a", "b").withIndex()) {    // k = 1
            if (i < 1) sample += item
            else { val j = rnd.nextInt(i); if (j < 1) sample[j] = item }   // nextInt(i), not nextInt(i + 1)
        }
        if (sample[0] == "a") keptA++
    }
    println(keptA)
}
