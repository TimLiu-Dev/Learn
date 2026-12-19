// A cache with 64-byte blocks and 128 sets: which tag, set and offset does an address get?
fun main() {
    val address = 0x12345
    val offset = address % 64
    val block = address / 64
    val set = block % 128
    val tag = block / 128
    println("tag $tag, set $set, offset $offset")
}
