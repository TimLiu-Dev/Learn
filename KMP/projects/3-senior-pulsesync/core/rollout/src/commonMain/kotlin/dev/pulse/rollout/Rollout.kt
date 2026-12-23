package dev.pulse.rollout

public enum class Mode {
    /** Old code only. */
    LEGACY,
    /** Users get the old answer. The new code also runs, and differences are reported. */
    SHADOW,
    /** New code, with the old code as a safety net. */
    SHARED,
}

/** Sent by your config service. Percentages are 0 to 100. */
public data class RolloutConfig(val shadowPercent: Int, val sharedPercent: Int, val killSwitch: Boolean = false)

/** What gets logged. It names keys, never contents, so no user data leaves the phone. */
public sealed interface MigrationEvent {
    public data class Mismatch(val missing: Set<String>, val extra: Set<String>, val different: Set<String>) : MigrationEvent
    public data class SharedFailed(val errorType: String) : MigrationEvent
}

/** The same user always lands in the same bucket (0 to 99) for the same feature. FNV-1a, as in the lesson 43 drill. */
public fun bucket(feature: String, userId: String): Int {
    var hash = 0x811C9DC5u
    for (byte in "$feature:$userId".encodeToByteArray()) hash = (hash xor byte.toUByte().toUInt()) * 16777619u
    return (hash % 100u).toInt()
}
