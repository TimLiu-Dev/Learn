fun main() {
    val d = longArrayOf(0, 3, 0, -3)          // one row of D = AB - C
    var misses = 0
    for (mask in 0 until 16) {                // every 0/1 vector r of length 4
        val dot = (0 until 4).sumOf { j -> d[j] * ((mask shr j) and 1) }
        if (dot == 0L) misses++
    }
    println(misses)
}
