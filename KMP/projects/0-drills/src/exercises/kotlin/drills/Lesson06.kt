package drills

/**
 * Decide whether a background sync may run.
 *  - offline                                   -> WAIT_FOR_NETWORK (check this first)
 *  - below 20% and not charging                -> WAIT_FOR_POWER
 *  - anything else                             -> RUN_NOW
 *
 * Notice the parameters are interfaces, so the tests can pass fakes and no phone is needed.
 */
class SyncPolicy(private val power: PowerReader, private val network: NetworkReader) {
    fun decide(): SyncDecision = TODO("Lesson 06")
}
