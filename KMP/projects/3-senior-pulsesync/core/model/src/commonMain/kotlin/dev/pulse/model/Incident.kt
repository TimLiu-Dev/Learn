package dev.pulse.model

import kotlinx.serialization.Serializable

@Serializable
public enum class Severity { LOW, HIGH, CRITICAL }

@Serializable
public enum class IncidentStatus { OPEN, ACKNOWLEDGED, RESOLVED }

@Serializable
public data class Incident(
    val id: String,
    val title: String,
    val severity: Severity,
    val status: IncidentStatus,
)
