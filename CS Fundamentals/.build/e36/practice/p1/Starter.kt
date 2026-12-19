sealed interface S
data class Decl(val name: String, val line: Int) : S
data class Use(val name: String, val line: Int) : S
data class Block(val body: List<S>) : S

fun resolve(program: List<S>): List<String> =
    TODO("keep a stack of scopes: push one per block, look names up innermost first")
