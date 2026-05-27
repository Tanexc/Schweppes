package ru.mephi.schweppes.tool.sneps.domain.model

import kotlinx.serialization.Serializable

@Serializable
data class SnipProcessId(val value: String)

@Serializable
data class SnipChannelId(val value: String)

@Serializable
enum class SnipProcessState {
    Ready,
    Waiting,
    Running,
    Reported,
    Suspended,
    Completed,
    Failed
}

@Serializable
data class SnipRequest(
    val id: String,
    val goal: Atom,
    val requester: SnipProcessId? = null,
    val context: ContextName = SnepsDefaults.DefaultContext,
    val depth: Int = 0
)

@Serializable
data class SnipReport(
    val id: String,
    val requestId: String,
    val substitution: Substitution = Substitution(),
    val support: Set<NodeId> = emptySet(),
    val positive: Boolean = true,
    val derived: Atom? = null
)

@Serializable
data class SnipChannel(
    val id: SnipChannelId,
    val from: SnipProcessId,
    val to: SnipProcessId,
    val requests: List<SnipRequest> = emptyList(),
    val reports: List<SnipReport> = emptyList()
)

@Serializable
data class SnipProcess(
    val id: SnipProcessId,
    val goal: Atom,
    val state: SnipProcessState = SnipProcessState.Ready,
    val incoming: Set<SnipChannelId> = emptySet(),
    val outgoing: Set<SnipChannelId> = emptySet(),
    val substitutions: Set<Substitution> = emptySet(),
    val support: Set<NodeId> = emptySet(),
    val depth: Int = 0
)

@Serializable
data class SnipAgendaItem(
    val priority: Int,
    val request: SnipRequest
)

@Serializable
data class SnipTraceEvent(
    val phase: String,
    val message: String,
    val process: SnipProcessId? = null,
    val request: SnipRequest? = null,
    val report: SnipReport? = null
)

@Serializable
data class SnipRunResult(
    val reports: List<SnipReport>,
    val trace: List<SnipTraceEvent>,
    val processes: List<SnipProcess>,
    val channels: List<SnipChannel>
)
