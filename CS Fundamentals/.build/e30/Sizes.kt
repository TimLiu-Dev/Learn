data class Person(val name: String, var age: Int)

fun sizeInFunction(a: IntArray) = a.size          // an array always knows its length

fun main() {
    println("Byte ${Byte.SIZE_BYTES}, Short ${Short.SIZE_BYTES}, Int ${Int.SIZE_BYTES}, Long ${Long.SIZE_BYTES}, Char ${Char.SIZE_BYTES}")

    val a = intArrayOf(10, 20, 30, 40)
    println("a.size = ${a.size} here, ${sizeInFunction(a)} inside a function")
    try {
        a[4] = 50                                   // C would write past the end
    } catch (e: ArrayIndexOutOfBoundsException) {
        println("a[4]: ${e.message}")
    }

    val s = "naïve"
    println("length ${s.length} chars, ${s.encodeToByteArray().size} UTF-8 bytes, no terminator")

    val ada = Person("Ada", 36)
    val alias = ada                                 // copies the reference, like a C pointer
    val copy = ada.copy()                           // copies the object, like a C struct assignment
    alias.age = 99
    copy.age = 37
    println("ada.age ${ada.age}, copy.age ${copy.age}")
}
