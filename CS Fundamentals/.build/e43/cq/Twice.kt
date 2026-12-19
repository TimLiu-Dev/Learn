class Node(val data: Double) { var grad = 0.0 }

fun main() {
    val x = Node(3.0)
    val upstream = 1.0                 // dL/dy for y = x * x
    // the product rule hands each factor "the other factor times upstream"
    x.grad = x.data * upstream         // x as the left factor
    x.grad = x.data * upstream         // x as the right factor
    val first = x.grad
    x.grad = 0.0
    x.grad += x.data * upstream
    x.grad += x.data * upstream
    println("$first ${x.grad}")
}
