sealed interface S
data class Decl(val name: String, val line: Int) : S
data class Use(val name: String, val line: Int) : S
data class Block(val body: List<S>) : S

fun resolve(program: List<S>): List<String> {
    val errors = mutableListOf<String>()
    val declared = mutableSetOf<String>()                         // one flat set: no block structure

    fun walk(body: List<S>) {
        for (s in body) when (s) {
            is Decl -> if (!declared.add(s.name)) errors += "line ${s.line}: '${s.name}' already declared in this block"
            is Use -> if (s.name !in declared) errors += "line ${s.line}: undefined '${s.name}'"
            is Block -> walk(s.body)
        }
    }

    walk(program)
    return errors
}
