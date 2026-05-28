package ru.mephi.schweppes.tool.sneps.domain.model

import kotlinx.serialization.Serializable

/**
 * Structured result returned by the SNePSUL / SNePSLOG runner. This is the spec-shaped
 * counterpart to [SnepsUlExecutionResult] which the existing runner produces today; the
 * runner can convert per-command results to this aggregate via [CommandResult.from].
 */
@Serializable
data class CommandResult(
    val outputs: List<String> = emptyList(),
    val errors: List<DiagnosticMessage> = emptyList(),
    val warnings: List<DiagnosticMessage> = emptyList(),
    val producedNodes: List<NodeId> = emptyList(),
    val changedGraph: Boolean = false,
    val journalEvents: List<InferenceJournalEvent> = emptyList()
) {
    companion object {
        fun empty(): CommandResult = CommandResult()

        fun from(results: List<SnepsUlExecutionResult>): CommandResult {
            val outputs = results.flatMap { it.output }
            val errors = results.flatMap { res ->
                res.errors.map { DiagnosticMessage(reason = it, commandText = res.command.toString()) }
            }
            return CommandResult(
                outputs = outputs,
                errors = errors,
                changedGraph = results.any { it.command !is SnepsUlCommand.ListContexts && it.command !is SnepsUlCommand.ListNodes }
            )
        }
    }
}

@Serializable
data class DiagnosticMessage(
    val line: Int = 0,
    val column: Int = 0,
    val commandText: String = "",
    val reason: String,
    val severity: DiagnosticSeverity = DiagnosticSeverity.ERROR
)

@Serializable
enum class DiagnosticSeverity { INFO, WARNING, ERROR }
