package ru.mephi.schweppes.feature.redactor.presentation

import ru.mephi.schweppes.domain.model.ProjectFile

data class RedactorUiState(
    val projectDir: ProjectFile? = null,
    val activeFile: ProjectFile? = null,
    val openedFiles: List<ProjectFile> = emptyList(),
    val redactorText: String = "",
    val snepsOutput: List<String> = emptyList(),
    val graphPreviewPng: ByteArray? = null,
    val graphPreviewMessage: String? = null,
    val isGraphPreviewLoading: Boolean = false,
)
