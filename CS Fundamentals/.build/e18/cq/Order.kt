fun main() {
    val xs = FloatArray(9) { if (it == 0) 1e8f else 1f }   // 1e8, then eight 1s
    var forward = 0f
    for (x in xs) forward += x
    var backward = 0f
    for (x in xs.reversed()) backward += x
    println("${forward.toLong()} ${backward.toLong()}")
}
