package ru.mephi.schweppes.tool.sneps.dto

import kotlinx.serialization.Serializable
import ru.mephi.schweppes.tool.sneps.domain.model.*

@Serializable
data class AssertInstanceRequest(val individual: String, val concept: String)

@Serializable
data class InstanceCheckRequest(val individual: String, val concept: String)

@Serializable
data class InstanceCheckResponse(val result: Boolean)

@Serializable
data class FrameSlotDto(val name: String, val concept: String, val required: Boolean = true, val many: Boolean = false)

@Serializable
data class DefineFrameRequest(val name: String, val definition: String, val slots: List<FrameSlotDto>)

@Serializable
data class AssertFrameInstanceRequest(val name: String, val frame: String, val arguments: Map<String, Set<String>>)

@Serializable
data class ScriptRunRequest(val script: String)

@Serializable
data class ScriptRunResponse(val outputs: List<String>, val errors: List<ScriptErrorResponse>, val snapshot: SnepsSnapshot? = null)

@Serializable
data class ScriptErrorResponse(val lineNumber: Int, val input: String, val message: String)

@Serializable
data class GraphResponse(val dot: String, val graph: KnowledgeGraph)

@Serializable
data class SnapshotResponse(val snapshot: SnepsSnapshot)
