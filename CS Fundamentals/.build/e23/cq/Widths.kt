fun bits(max: Long) = 64 - java.lang.Long.numberOfLeadingZeros(max)

fun main() {
    // Bits per value when bit-packing a column whose largest value is max
    println(listOf(0L, 1L, 255L, 256L).map(::bits))
}
