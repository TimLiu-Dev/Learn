package drills

import kotlin.test.*

class Lesson06Test {
    private class FakePower(override val percent: Int, override val isCharging: Boolean = false) : PowerReader
    private class FakeNetwork(override val isOnline: Boolean, override val isMetered: Boolean = false) : NetworkReader

    private fun decide(percent: Int, charging: Boolean, online: Boolean) =
        SyncPolicy(FakePower(percent, charging), FakeNetwork(online)).decide()

    @Test fun healthy_phone_syncs() = assertEquals(SyncDecision.RUN_NOW, decide(80, false, true))
    @Test fun offline_wins_over_low_battery() = assertEquals(SyncDecision.WAIT_FOR_NETWORK, decide(5, false, false))
    @Test fun low_battery_waits() = assertEquals(SyncDecision.WAIT_FOR_POWER, decide(19, false, true))
    @Test fun twenty_percent_is_enough() = assertEquals(SyncDecision.RUN_NOW, decide(20, false, true))
    @Test fun charging_overrides_low_battery() = assertEquals(SyncDecision.RUN_NOW, decide(3, true, true))
}
