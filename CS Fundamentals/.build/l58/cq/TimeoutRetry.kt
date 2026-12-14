// A lending service in another process. The loan is stored, then the reply is lost.
class RemoteLending {
    val loans = mutableListOf<String>()
    private var dropNextReply = true

    fun lend(copy: String): String {
        loans += copy                                   // the work happens...
        if (dropNextReply) { dropNextReply = false; throw RuntimeException("timed out") }   // ...the reply doesn't arrive
        return "Lent $copy"
    }
}

fun main() {
    val remote = RemoteLending()
    val answer = try { remote.lend("C-1") } catch (e: RuntimeException) { remote.lend("C-1") }   // "just retry"
    println("$answer, loans=${remote.loans.size}")
}
