fun main() {
    val bits = listOf(false, true)
    // "for every x there is a y with x != y"
    val forallExists = bits.all { x -> bits.any { y -> x != y } }
    // "there is a y such that for every x, x != y"
    val existsForall = bits.any { y -> bits.all { x -> x != y } }
    println("$forallExists $existsForall")
}
