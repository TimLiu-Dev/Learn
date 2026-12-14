fun interface Handler {
    fun handle(feature: String, input: String): String
}

// The mistake: a "migrated" feature still runs the legacy code first, just in case.
class StranglerRouter(private val legacy: Handler, private val modern: Handler) {
    val mismatches = mutableListOf<String>()
    private val migrated = mutableSetOf<String>()
    private val shadowed = mutableSetOf<String>()

    fun migrate(feature: String) { shadowed -= feature; migrated += feature }
    fun shadow(feature: String) { shadowed += feature }

    fun handle(feature: String, input: String): String {
        val old = legacy.handle(feature, input)
        if (feature in migrated) return modern.handle(feature, input)
        if (feature in shadowed) {
            val new = modern.handle(feature, input)
            if (old != new) mismatches += "$feature($input): legacy=$old modern=$new"
        }
        return old
    }
}
