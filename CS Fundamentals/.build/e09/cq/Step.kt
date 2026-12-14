fun main() {
    // loss(w) = (w - 3)^2, so d(loss)/dw = 2 * (w - 3)
    var w = 0.0
    val lr = 0.25
    repeat(3) {
        w -= lr * 2 * (w - 3)
    }
    println(w)
}
