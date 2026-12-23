package dev.pulse.rollout

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

public fun RolloutConfig.modeFor(feature: String, userId: String): Mode {
    val bucket = bucket(feature, userId)
    return when {
        killSwitch -> Mode.LEGACY
        bucket < sharedPercent -> Mode.SHARED
        bucket < sharedPercent + shadowPercent -> Mode.SHADOW
        else -> Mode.LEGACY
    }
}

public class MigratingLoader<T>(
    private val legacy: suspend () -> List<T>,
    private val shared: suspend () -> List<T>,
    private val key: (T) -> String,
    private val scope: CoroutineScope,
    private val report: (MigrationEvent) -> Unit,
) {
    public suspend fun load(mode: Mode): List<T> = when (mode) {
        Mode.LEGACY -> legacy()
        Mode.SHADOW -> legacy().also { old ->
            scope.launch { sharedOrNull()?.let { new -> compare(old, new)?.let(report) } }
        }
        Mode.SHARED -> sharedOrNull() ?: legacy()
    }

    // Catching everything is right here, and almost nowhere else: this is the wall between
    // unproven code and users. Cancellation still has to pass through it.
    private suspend fun sharedOrNull(): List<T>? = try {
        shared()
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        report(MigrationEvent.SharedFailed(e::class.simpleName ?: "Unknown"))
        null
    }

    private fun compare(old: List<T>, new: List<T>): MigrationEvent.Mismatch? {
        val before = old.associateBy(key)
        val after = new.associateBy(key)
        val result = MigrationEvent.Mismatch(
            missing = before.keys - after.keys,
            extra = after.keys - before.keys,
            different = before.keys.filterTo(HashSet()) { it in after && before[it] != after[it] },
        )
        return result.takeIf { it.missing.isNotEmpty() || it.extra.isNotEmpty() || it.different.isNotEmpty() }
    }
}
