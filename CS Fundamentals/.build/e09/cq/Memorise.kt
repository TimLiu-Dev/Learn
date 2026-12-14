fun main() {
    val train = mapOf(1 to "spam", 2 to "ham", 3 to "spam", 4 to "ham")
    val test = mapOf(5 to "spam", 6 to "ham", 7 to "ham", 2 to "ham")
    // The "model" remembers every training answer and otherwise guesses "spam".
    fun predict(id: Int) = train[id] ?: "spam"
    val trainRight = train.count { (id, label) -> predict(id) == label }
    val testRight = test.count { (id, label) -> predict(id) == label }
    println("$trainRight/4 $testRight/4")
}
