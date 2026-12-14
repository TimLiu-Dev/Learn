fun depth(n: Int): Int = if (n == 0) 0 else 1 + depth(n - 1)

fun main() {
    val result = try {
        depth(10_000_000)
        "ok"
    } catch (e: Exception) {
        "exception"
    } catch (e: Throwable) {
        e.javaClass.simpleName
    }
    println(result)
}
