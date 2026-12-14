fun main() {
    val log = listOf("a", "b", "c", "d")
    var committed = 0
    val done = mutableListOf<String>()
    for (attempt in 1..2) {
        var pos = committed                              // a restart resumes here
        while (pos < log.size) {
            if (attempt == 1 && log[pos] == "d") break   // crash
            done += log[pos]
            pos++
            if (pos % 2 == 0) committed = pos            // commit every 2 records
        }
    }
    println(done)
}
