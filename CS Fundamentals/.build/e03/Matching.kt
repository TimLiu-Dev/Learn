import java.util.ArrayDeque

// Bipartite matching as max-flow: source -> each person -> each job they can do -> sink, capacity 1.
val canDo = linkedMapOf(
    "Ana" to listOf("backend", "mobile"),
    "Ben" to listOf("backend"),
    "Chen" to listOf("mobile", "data"),
    "Dee" to listOf("data", "ops"),
)
val jobs = canDo.values.flatten().distinct()
val names = listOf("s") + canDo.keys + jobs + "t"      // vertex i is names[i]

fun main() {
    val n = names.size; val s = 0; val t = n - 1
    val cap = Array(n) { IntArray(n) }
    val adj = List(n) { linkedSetOf<Int>() }
    fun add(u: Int, v: Int) { cap[u][v] = 1; adj[u] += v; adj[v] += u }
    for ((person, js) in canDo) {
        val p = names.indexOf(person)
        add(s, p)
        for (j in js) add(p, names.indexOf(j))
    }
    for (j in jobs) add(names.indexOf(j), t)

    var matched = 0
    while (true) {                                     // Edmonds–Karp, as in MaxFlow.kt
        val parent = IntArray(n) { -1 }.also { it[s] = s }
        val queue = ArrayDeque(listOf(s))
        while (queue.isNotEmpty() && parent[t] == -1) {
            val u = queue.removeFirst()
            for (v in adj[u]) if (parent[v] == -1 && cap[u][v] > 0) { parent[v] = u; queue.addLast(v) }
        }
        if (parent[t] == -1) break
        val path = generateSequence(t) { if (it == s) null else parent[it] }.toList().reversed()
        for ((u, v) in path.zipWithNext()) { cap[u][v]--; cap[v][u]++ }   // every capacity is 1
        matched++
        println("augment " + path.joinToString(" -> ") { names[it] })
    }
    println("$matched of ${canDo.size} people matched:")
    for (person in canDo.keys) {
        val p = names.indexOf(person)
        val job = jobs.firstOrNull { cap[names.indexOf(it)][p] == 1 }   // flow on p -> job leaves 1 on job -> p
        println("  $person -> ${job ?: "nothing"}")
    }
}
