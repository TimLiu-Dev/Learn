fun main() {
    val s = "abab"
    val sa = s.indices.sortedBy { s.substring(it) }
    println(sa)
}
