data class Op(val name: String, val pops: Int, val pushes: Int, val jump: Int? = null, val falls: Boolean = true)

fun maxStack(code: List<Op>): Int =
    TODO("a worklist of (index, height) from (0, 0); remember the height seen at each index")
