package drills

class SyncPolicy(private val power: PowerReader, private val network: NetworkReader) {
    fun decide(): SyncDecision = when {
        !network.isOnline -> SyncDecision.WAIT_FOR_NETWORK
        power.percent < 20 && !power.isCharging -> SyncDecision.WAIT_FOR_POWER
        else -> SyncDecision.RUN_NOW
    }
}
