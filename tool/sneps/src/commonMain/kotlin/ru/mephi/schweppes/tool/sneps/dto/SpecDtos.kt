package ru.mephi.schweppes.tool.sneps.dto

import kotlinx.serialization.Serializable

/**
 * Additive spec-shaped DTOs for the Phase 2 backend additions.
 *
 * These DTOs live alongside the existing [InferenceJournalEventDto], [FrameSlotEditorDto] etc.
 * so the UI layer can opt-in to the richer shapes without breaking current consumers.
 */

@Serializable
data class ContextDto(
    val id: String,
    val name: String,
    val aliases: List<String> = emptyList(),
    val hypothesisIds: List<String> = emptyList(),
    val assertedNodeIds: List<String> = emptyList(),
    val restrictionSetIds: List<String> = emptyList(),
    val derivedSupports: Map<String, List<String>> = emptyMap()
)

@Serializable
data class RelationDto(
    val name: String,
    val converse: String? = null,
    val isPredefined: Boolean = false
)

@Serializable
data class FrameDefinitionDto(
    val name: String,
    val parents: List<String> = emptyList(),
    val gloss: String = "",
    val slots: List<FrameSlotDto> = emptyList()
)

@Serializable
data class FrameSlotDto(
    val name: String,
    val required: Boolean = false,
    val valueType: String? = null
)

@Serializable
data class WireDto(
    val relation: String,
    val fillers: List<String>
)

@Serializable
data class ContradictionDto(
    val id: String,
    val nodeIds: List<String> = emptyList(),
    val description: String = ""
)

@Serializable
data class BeliefRevisionStateDto(
    val active: Boolean = false,
    val contradictions: List<ContradictionDto> = emptyList(),
    val culpritCandidates: List<String> = emptyList(),
    val selectedCulprits: List<String> = emptyList()
)

/**
 * Extended journal-event shape mirroring [ru.mephi.schweppes.tool.sneps.domain.model.InferenceJournalEvent].
 * Provided in addition to the existing legacy [InferenceJournalEventDto] (phase/message/payload).
 */
@Serializable
data class InferenceJournalEventV2Dto(
    val type: String,
    val description: String,
    val nodeIds: List<String> = emptyList(),
    val timestamp: Long = 0L,
    val payload: Map<String, String> = emptyMap()
)

@Serializable
data class CommandResultDto(
    val outputs: List<String> = emptyList(),
    val errors: List<DiagnosticMessageDto> = emptyList(),
    val warnings: List<DiagnosticMessageDto> = emptyList(),
    val producedNodeIds: List<String> = emptyList(),
    val changedGraph: Boolean = false,
    val journalEvents: List<InferenceJournalEventV2Dto> = emptyList()
)

@Serializable
data class DiagnosticMessageDto(
    val line: Int = 0,
    val column: Int = 0,
    val commandText: String = "",
    val reason: String = "",
    val severity: String = "ERROR"
)
