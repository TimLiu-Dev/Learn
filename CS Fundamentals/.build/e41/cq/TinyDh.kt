fun main() {
    val p = 23L; val g = 5L
    fun pow(b: Long, e: Long) = (1..e).fold(1L) { acc, _ -> acc * b % p }
    val a = 6L; val b = 15L                   // Alice's and Bob's secrets
    val bigA = pow(g, a); val bigB = pow(g, b)  // what they send
    println("${pow(bigB, a)} ${pow(bigA, b)}")
}
