package ru.mephi.schweppes.tool.sneps.domain

sealed interface SnepsPreviewResult {
    data class Success(
        val pngBytes: ByteArray,
        val diagnostics: List<String> = emptyList(),
    ) : SnepsPreviewResult

    data class Error(
        val message: String,
        val diagnostics: List<String> = emptyList(),
    ) : SnepsPreviewResult
}
