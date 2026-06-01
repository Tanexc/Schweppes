package ru.mephi.schweppes.feature.redactor.presentation

import ru.mephi.schweppes.domain.model.ProjectFile
import ru.mephi.schweppes.tool.sneps.graphviz.GraphvizExportMode

data class RedactorUiState(
    val projectDir: ProjectFile? = null,
    val activeFile: ProjectFile? = null,
    val openedFiles: List<ProjectFile> = emptyList(),
    val redactorText: String = "",
    val snepsOutput: List<String> = emptyList(),
    val graphExportMode: GraphvizExportMode = GraphvizExportMode.SEMANTIC_SHORT,
    val graphPreviewPng: ByteArray? = null,
    val graphPreviewMessage: String? = null,
    val graphPreviewDiagnostics: List<String> = emptyList(),
    val isGraphPreviewLoading: Boolean = false,
)
