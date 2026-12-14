package katas

fun main() {
    val roads = listOf(Edge(0, 1, 4), Edge(0, 2, 1), Edge(2, 1, 2), Edge(1, 2, -1),
        Edge(1, 3, 1), Edge(2, 3, 5), Edge(3, 0, 2), Edge(4, 0, 7))
    println("all pairs from 4: ${allPairs(5, roads)[4]}")
    val grid = listOf("..........", "....#.....", "....#.....", "....#.....", "..........")
    val a = gridRoute(grid, 2 to 1, 2 to 8)!!
    val d = gridRoute(grid, 2 to 1, 2 to 8, heuristic = false)!!
    println("grid: distance ${a.dist}, a-star expanded ${a.expanded}, dijkstra expanded ${d.expanded}")
    val net = FlowNetwork(6)
    for ((u, v, c) in listOf(Triple(0, 1, 2), Triple(0, 2, 3), Triple(1, 3, 3), Triple(1, 4, 1),
        Triple(2, 3, 1), Triple(2, 4, 1), Triple(3, 5, 2), Triple(4, 5, 3))) net.add(u, v, c)
    println("tinyFN max flow: ${net.maxFlow(0, 5)}, source side ${net.sourceSide(0).sorted()}")
    println(assign(linkedMapOf("Ana" to listOf("backend", "mobile"), "Ben" to listOf("backend"),
        "Chen" to listOf("mobile", "data"), "Dee" to listOf("data", "ops"))))
}
