fun gcd(a: Int, b: Int): Int = if (b == 0) a else gcd(b, a % b)

fun main() {
    val n = 21; val a = 2
    var r = 1; var p = a % n
    while (p != 1) { p = p * a % n; r++ }          // smallest r > 0 with a^r mod n == 1
    var half = 1; repeat(r / 2) { half = half * a % n }
    println("$r ${gcd(half - 1, n)} ${gcd(half + 1, n)}")
}
