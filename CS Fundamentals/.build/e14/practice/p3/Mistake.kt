data class Sel(val name: String, val children: List<Sel>)

fun parse(query: String): Sel {                           // given: names and braces only
    val tokens = Regex("[{}]|\\w+").findAll(query).map { it.value }.toList()
    var pos = 0
    fun selections(): List<Sel> {
        check(tokens[pos++] == "{")
        val out = mutableListOf<Sel>()
        while (tokens[pos] != "}") {
            val name = tokens[pos++]
            out += Sel(name, if (pos < tokens.size && tokens[pos] == "{") selections() else emptyList())
        }
        pos++
        return out
    }
    return Sel("query", selections())
}

fun cost(sel: Sel, listSize: Map<String, Int>): Int =
    sel.children.sumOf { 1 + cost(it, listSize) * (listSize[it.name] ?: 1) }     // multiplies only the children

fun allowed(query: Sel, listSize: Map<String, Int>, limit: Int): Boolean = cost(query, listSize) <= limit
