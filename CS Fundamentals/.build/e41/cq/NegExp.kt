import java.math.BigInteger

fun main() {
    val seven = BigInteger.valueOf(7)
    println(BigInteger.valueOf(3).modPow(BigInteger.valueOf(-1), seven))
}
