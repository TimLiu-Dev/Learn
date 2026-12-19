sealed interface S
data class Decl(val name: String, val line: Int) : S
data class Use(val name: String, val line: Int) : S
data class Block(val body: List<S>) : S

fun resolve(program: List<S>): List<String> {
    val errors = mutableListOf<String>()
    val scopes = ArrayDeque<MutableSet<String>>()                 // innermost block last

    fun walk(body: List<S>) {
        scopes.addLast(mutableSetOf())
        for (s in body) when (s) {
            is Decl -> if (!scopes.last().add(s.name)) errors += "line ${s.line}: '${s.name}' already declared in this block"
            is Use -> if (scopes.none { s.name in it }) errors += "line ${s.line}: undefined '${s.name}'"
            is Block -> walk(s.body)
        }
        scopes.removeLast()                                       // the block's names go out of scope
    }

    walk(program)
    return errors
}
