fun main() {
    val blocks = 12 + 1024 + 1024 * 1024     // direct + single + double indirect
    println(blocks * 4096)                   // bytes, with 4 KB blocks
}
