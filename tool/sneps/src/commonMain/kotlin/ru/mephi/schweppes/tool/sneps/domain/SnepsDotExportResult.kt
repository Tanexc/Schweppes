package ru.mephi.schweppes.tool.sneps.domain

sealed interface SnepsDotExportResult {
    data class Success(
        val dot: String,
        val diagnostics: List<String> = emptyList(),
    ) : SnepsDotExportResult

    data class Error(
        val message: String,
        val diagnostics: List<String> = emptyList(),
    ) : SnepsDotExportResult
}
