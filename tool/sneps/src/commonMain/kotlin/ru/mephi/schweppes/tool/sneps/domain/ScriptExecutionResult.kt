package ru.mephi.schweppes.tool.sneps.domain

internal data class ScriptExecutionResult(
    val outputs: List<String>,
    val errors: List<ScriptExecutionError>
)

internal data class ScriptExecutionError(
    val lineNumber: Int,
    val input: String,
    val message: String
)

internal fun ScriptExecutionResult.toOutputLines(): List<String> =
    outputs + errors.map { error ->
        "Error line ${error.lineNumber}: ${error.message}\n${error.input}"
    }
