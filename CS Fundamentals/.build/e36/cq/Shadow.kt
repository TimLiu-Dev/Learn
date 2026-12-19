fun main() {
    val x = 1
    val r = run {
        val x = x + 10      // a new x, in the lambda's scope
        x * 2
    }
    println("$r $x")
}
