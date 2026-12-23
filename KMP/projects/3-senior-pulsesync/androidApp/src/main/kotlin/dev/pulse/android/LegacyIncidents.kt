package dev.pulse.android

import dev.pulse.model.Incident
import dev.pulse.model.IncidentStatus
import dev.pulse.model.Severity
import kotlinx.coroutines.delay

/** Stands in for the five-year-old Android code you are replacing. It polls, and it has one old bug. */
class LegacyIncidents {
    suspend fun load(): List<Incident> {
        delay(300)
        return listOf(
            Incident("db", "Database replies are slow", Severity.HIGH, IncidentStatus.OPEN),
            Incident("pay", "Payments failing in Spain", Severity.HIGH, IncidentStatus.OPEN), // should be CRITICAL
            Incident("img", "Some images load twice", Severity.LOW, IncidentStatus.ACKNOWLEDGED),
        )
    }
}
