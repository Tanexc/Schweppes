package ru.mephi.schweppes.tool.sneps.dto

import kotlinx.serialization.Serializable

@Serializable
data class CanvasGraphDto(
    val nodes: List<CanvasNodeDto>,
    val edges: List<CanvasEdgeDto>,
    val layout: String = "dagre-lr"
)

@Serializable
data class CanvasNodeDto(
    val id: String,
    val label: String,
    val type: String,
    val properties: Map<String, String> = emptyMap()
)

@Serializable
data class CanvasEdgeDto(
    val id: String,
    val from: String,
    val to: String,
    val label: String,
    val type: String = label
)

@Serializable
data class NodeInspectorDto(
    val id: String,
    val label: String,
    val kind: String,
    val asserted: Boolean,
    val outgoing: Map<String, List<String>>,
    val incoming: Map<String, List<String>>,
    val supports: List<String> = emptyList()
)

@Serializable
data class FrameEditorDto(
    val name: String,
    val definition: String,
    val slots: List<FrameSlotEditorDto>
)

@Serializable
data class FrameSlotEditorDto(
    val name: String,
    val domain: String,
    val required: Boolean,
    val many: Boolean
)

@Serializable
data class InferenceJournalDto(
    val events: List<InferenceJournalEventDto>
)

@Serializable
data class InferenceJournalEventDto(
    val phase: String,
    val message: String,
    val payload: Map<String, String> = emptyMap()
)

@Serializable
data class DemoReplayDto(
    val steps: List<DemoReplayStepDto>,
    val currentStep: Int = 0
)

@Serializable
data class DemoReplayStepDto(
    val index: Int,
    val input: String,
    val output: List<String>,
    val errors: List<String> = emptyList()
)
