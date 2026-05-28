package ru.mephi.schweppes.tool.sneps.domain

sealed interface SnepsPreviewResult {
    data class Success(val pngBytes: ByteArray) : SnepsPreviewResult

    data class Error(val message: String) : SnepsPreviewResult
}