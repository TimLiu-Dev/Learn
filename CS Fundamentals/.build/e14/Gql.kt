// A tiny GraphQL-style executor: a query parser, resolvers per field, the N+1 problem, and a DataLoader fix.
data class Sel(val name: String, val children: List<Sel>)

fun parse(query: String): Sel {                           // only names and braces: { books { title } }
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

fun depth(s: Sel): Int = if (s.children.isEmpty()) 0 else 1 + s.children.maxOf { depth(it) }

// ---- the "database" ----
data class Book(val title: String, val authorId: Int)
data class Author(val id: Int, val name: String)
object Query

val authors = mapOf(1 to Author(1, "Ursula K. Le Guin"), 2 to Author(2, "Frank Herbert"))
val books = listOf(Book("A Wizard of Earthsea", 1), Book("Dune", 2), Book("The Dispossessed", 1))
val sql = mutableListOf<String>()
fun allBooks(): List<Book> { sql += "SELECT * FROM books"; return books }
fun authorById(id: Int): Author? { sql += "SELECT * FROM authors WHERE id = $id"; return authors[id] }
fun authorsByIds(ids: List<Int>): Map<Int, Author> { sql += "SELECT * FROM authors WHERE id IN (${ids.joinToString()})"; return ids.associateWith { authors.getValue(it) } }

// ---- DataLoader: collect keys during one level ("tick"), fetch them in one batch ----
class Later<T>(val get: () -> T)

class DataLoader<K, V>(private val batch: (List<K>) -> Map<K, V>) {
    private val queue = LinkedHashSet<K>()               // a set: the same key is fetched once
    private val cache = HashMap<K, V>()
    fun load(key: K): Later<V?> { if (key !in cache) queue += key; return Later { cache[key] } }
    fun dispatch() { if (queue.isNotEmpty()) { cache += batch(queue.toList()); queue.clear() } }
}

// ---- the executor: breadth-first, one level at a time ----
class Task(val parent: Any, val sel: Sel, val out: MutableMap<String, Any?>)

fun execute(query: Sel, resolvers: Map<String, (Any) -> Any?>, loaders: List<DataLoader<*, *>>): Map<String, Any?> {
    val result = linkedMapOf<String, Any?>()
    var level = query.children.map { Task(Query, it, result) }
    while (level.isNotEmpty()) {
        val raw = level.map { t -> resolvers.getValue("${t.parent::class.simpleName}.${t.sel.name}")(t.parent) }
        loaders.forEach { it.dispatch() }                // end of the tick: one batch per loader
        val next = mutableListOf<Task>()
        level.forEachIndexed { i, t ->
            val v = raw[i].let { if (it is Later<*>) it.get() else it }
            t.out[t.sel.name] = shape(v, t.sel, next)
        }
        level = next
    }
    return result
}

fun shape(v: Any?, sel: Sel, next: MutableList<Task>): Any? = when {
    sel.children.isEmpty() || v == null -> v             // a scalar: execution ends here
    v is List<*> -> v.map { shape(it, sel, next) }
    else -> linkedMapOf<String, Any?>().also { m -> sel.children.forEach { next += Task(v, it, m) } }
}

fun json(v: Any?): String = when (v) {
    is Map<*, *> -> v.entries.joinToString(",", "{", "}") { "\"${it.key}\":${json(it.value)}" }
    is List<*> -> v.joinToString(",", "[", "]") { json(it) }
    is String -> "\"$v\""
    else -> v.toString()
}

fun main() {
    val common = mapOf<String, (Any) -> Any?>(
        "Query.books" to { _ -> allBooks() },
        "Book.title" to { b -> (b as Book).title },
        "Author.name" to { a -> (a as Author).name },
        "Author.books" to { a -> books.filter { it.authorId == (a as Author).id } })
    val query = parse("{ books { title author { name } } }")

    sql.clear()
    val naive = execute(query, common + ("Book.author" to { b -> authorById((b as Book).authorId) }), emptyList())
    println("naive resolvers: ${sql.size} queries"); sql.forEach { println("  $it") }

    sql.clear()
    val loader = DataLoader<Int, Author>(::authorsByIds)
    val batched = execute(query, common + ("Book.author" to { b -> loader.load((b as Book).authorId) }), listOf(loader))
    println("with a DataLoader: ${sql.size} queries"); sql.forEach { println("  $it") }
    println("same result: ${naive == batched}")
    println(json(batched))

    val evil = parse("{ books { author { books { author { books { title } } } } } }")
    for (q in listOf(query, evil))                       // nesting depth = how many { levels
        println("depth ${depth(q)}: " + if (depth(q) > 4) "rejected before execution (limit 4)" else "allowed")
}
