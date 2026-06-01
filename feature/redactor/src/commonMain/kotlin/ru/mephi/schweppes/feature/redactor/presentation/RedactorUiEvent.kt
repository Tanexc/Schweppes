package ru.mephi.schweppes.feature.redactor.presentation

import ru.mephi.schweppes.domain.model.ProjectFile
import ru.mephi.schweppes.tool.sneps.graphviz.GraphvizExportMode

sealed interface RedactorUiEvent {
    data object OnOpenProjectDir : RedactorUiEvent

    data class OnOpenFile(val file: ProjectFile) : RedactorUiEvent

    data class OnSelectFile(val file: ProjectFile) : RedactorUiEvent

    data class OnCloseFile(val file: ProjectFile) : RedactorUiEvent

    data class OnTextEdited(val text: String) : RedactorUiEvent

    data class OnCreateFile(
        val parentDirectory: ProjectFile,
        val filename: String,
        val isDirectory: Boolean,
    ) : RedactorUiEvent

    data object RunScript : RedactorUiEvent

    data object GeneratePreview : RedactorUiEvent

    data class SelectGraphExportMode(val mode: GraphvizExportMode) : RedactorUiEvent
}
