class Node(val disk: MutableMap<String, Int>) {
    var commitIndex = 0
}

fun main() {
    val disk = mutableMapOf("term" to 0)
    var node = Node(disk)
    node.disk["term"] = 5
    node.commitIndex = 9
    node = Node(disk)                         // crash and restart: a new object, the same disk
    println("${node.disk["term"]} ${node.commitIndex}")
}
