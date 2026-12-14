fun main() {
    val errors = 30
    val requests = 10_000
    val budget = 1 - 0.999
    val burn = errors / requests / budget
    println("burn rate: $burn")
}
