fun main() {
    val h = "polygenelubricants".hashCode()     // happens to be Int.MIN_VALUE
    println("${Math.abs(h) % 3} ${Math.floorMod(h, 3)}")
}
