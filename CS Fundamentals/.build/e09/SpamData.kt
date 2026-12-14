import java.util.Random

// ---- The data: 500 generated messages, about 20% spam (copy this part as given) ----
val SPAM = listOf("free", "win", "prize", "cash", "click", "offer", "urgent", "winner", "claim", "credit")
val HAM = listOf("meeting", "lunch", "tomorrow", "thanks", "report", "call", "home", "later", "project", "dinner")
val COMMON = listOf("you", "the", "now", "today", "please", "your", "a", "to", "for", "is")

class Message(val text: String, val spam: Boolean)

fun generate(count: Int, seed: Long): List<Message> {
    val rnd = Random(seed)
    return List(count) {
        val spam = rnd.nextDouble() < 0.2
        val words = List(5 + rnd.nextInt(5)) {
            val r = rnd.nextDouble()
            val pool = if (spam) {
                if (r < 0.45) SPAM else if (r < 0.60) HAM else COMMON
            } else {
                if (r < 0.08) SPAM else if (r < 0.58) HAM else COMMON
            }
            pool[rnd.nextInt(pool.size)]
        }
        Message(words.joinToString(" "), spam)
    }
}
// ---- end of the given part ----

fun main() {
    val data = generate(500, 2026)
    data.take(5).forEach { println((if (it.spam) "SPAM  " else "ham   ") + it.text) }
    println("${data.count { it.spam }} of ${data.size} are spam")
}
