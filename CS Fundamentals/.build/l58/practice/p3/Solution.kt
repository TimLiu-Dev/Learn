fun interface Handler {
    fun handle(feature: String, input: String): String
}

class StranglerRouter(private val legacy: Handler, private val modern: Handler) {
    val mismatches = mutableListOf<String>()
    private val migrated = mutableSetOf<String>()
    private val shadowed = mutableSetOf<String>()

    fun migrate(feature: String) {
        shadowed -= feature
        migrated += feature
    }

    fun shadow(feature: String) {
        shadowed += feature
    }

    fun handle(feature: String, input: String): String = when (feature) {
        in migrated -> modern.handle(feature, input)
        in shadowed -> {
            val old = legacy.handle(feature, input)
            val new = modern.handle(feature, input)
            if (old != new) mismatches += "$feature($input): legacy=$old modern=$new"
            old                                   // users still get the answer they always got
        }
        else -> legacy.handle(feature, input)
    }
}
