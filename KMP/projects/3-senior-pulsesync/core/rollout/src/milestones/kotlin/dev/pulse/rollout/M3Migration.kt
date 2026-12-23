package dev.pulse.rollout

import kotlinx.coroutines.CoroutineScope

/**
 * MILESTONE 3 - replace code in a live app without a big bang (lessons 39 and 43)
 *
 * modeFor
 *  - killSwitch -> LEGACY for everybody.
 *  - bucket < sharedPercent -> SHARED.
 *  - the next shadowPercent buckets -> SHADOW. Everyone else -> LEGACY.
 *
 * MigratingLoader.load(mode)
 *  - LEGACY: never touch the new code.
 *  - SHADOW: return the old answer WITHOUT waiting for the new code. Run the new code in [scope],
 *    compare by key (order does not matter) and report a Mismatch only if something differs.
 *    If the new code throws, report SharedFailed. The user must not notice.
 *  - SHARED: return the new answer. If it throws, report SharedFailed and return the old answer.
 *  - Cancellation is not a failure: never report it and never fall back because of it.
 *
 * Run: ./gradlew :core:rollout:jvmTest --tests "*M3*"
 */
public fun RolloutConfig.modeFor(feature: String, userId: String): Mode = Mode.LEGACY

public class MigratingLoader<T>(
    private val legacy: suspend () -> List<T>,
    private val shared: suspend () -> List<T>,
    private val key: (T) -> String,
    private val scope: CoroutineScope,
    private val report: (MigrationEvent) -> Unit,
) {
    public suspend fun load(mode: Mode): List<T> = legacy()
}
