package dev.pulse.incidents

import dev.pulse.model.Incident
import kotlin.experimental.ExperimentalObjCRefinement
import kotlin.native.HiddenFromObjC

public data class IncidentRow(val incident: Incident, val isSaving: Boolean)

public data class IncidentsState(
    val rows: List<IncidentRow> = emptyList(),
    val isLive: Boolean = false,
    /** The incident whose acknowledge failed, until dismissError() is called. */
    val failedId: String? = null,
)

/** Returns false when the server refused. Throws IOException when it could not be reached. */
@OptIn(ExperimentalObjCRefinement::class)
@HiddenFromObjC
public fun interface AcknowledgeApi {
    public suspend fun acknowledge(id: String): Boolean
}
