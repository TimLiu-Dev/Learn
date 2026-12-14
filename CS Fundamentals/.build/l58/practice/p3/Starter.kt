fun interface Handler {
    fun handle(feature: String, input: String): String
}

class StranglerRouter(private val legacy: Handler, private val modern: Handler) {
    val mismatches = mutableListOf<String>()

    fun migrate(feature: String): Unit = TODO("from now on, this feature goes to modern")
    fun shadow(feature: String): Unit = TODO("run both, answer with legacy, record differences")

    fun handle(feature: String, input: String): String = legacy.handle(feature, input)
}
