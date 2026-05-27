package ru.mephi.schweppes.feature.redactor

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.dp
import ru.mephi.schweppes.domain.model.ProjectFile
import ru.mephi.schweppes.feature.redactor.di.RedactorComponent
import ru.mephi.schweppes.feature.redactor.presentation.RedactorUiEvent
import ru.mephi.schweppes.feature.redactor.ui.CreateFileDialog
import ru.mephi.schweppes.feature.redactor.ui.FileTree
import ru.mephi.schweppes.feature.redactor.ui.OutputTerminal
import ru.mephi.schweppes.feature.redactor.ui.Slider
import ru.mephi.schweppes.feature.redactor.ui.ToolBar
import ru.mephi.schweppes.feature.redactor.ui.textredactor.TextRedactor
import ru.mephi.schweppes.feature.redactor.ui.textredactor.TextRedactorDefaults

@Composable
fun RedactorScreen(component: RedactorComponent) {
    val state by component.state.collectAsState()
    var createFileParentDir by remember { mutableStateOf<ProjectFile?>(null) }

    Column(
        Modifier.fillMaxSize()
            .background(MaterialTheme.colorScheme.surface.copy(0.9f))
    ) {
        var containerWidth by remember { mutableStateOf(0) }
        var containerHeight by remember { mutableStateOf(0) }
        var ratio by remember { mutableStateOf(0.2f) }
        var outputRatio by remember { mutableStateOf(0.28f) }

        ToolBar(
            onOpenProjectDir = { component.onEvent(RedactorUiEvent.OnOpenProjectDir) },
            onRunScript = { component.onEvent(RedactorUiEvent.RunScript) },
            onSelectFile = { file -> component.onEvent(RedactorUiEvent.OnSelectFile(file)) },
            onCloseFile = { file -> component.onEvent(RedactorUiEvent.OnCloseFile(file)) },
            openedFiles = state.openedFiles,
            activeFile = state.activeFile,
        )

        Column(
            Modifier
                .weight(1f)
                .fillMaxSize()
                .onSizeChanged { containerHeight = it.height }
        ) {
            Row(
                Modifier
                    .padding(4.dp)
                    .weight(1f - outputRatio)
                    .fillMaxSize()
                    .onSizeChanged { containerWidth = it.width }
            ) {
                FileTree(
                    projectDir = state.projectDir,
                    activeFile = state.activeFile,
                    onOpenFile = { file -> component.onEvent(RedactorUiEvent.OnOpenFile(file)) },
                    modifier = Modifier
                        .weight(ratio),
                    onNewFileInDirectory = { directory -> createFileParentDir = directory },
                )
                Slider(
                    containerWidth = containerWidth,
                    onDrag = { dragAmount ->
                        if (containerWidth > 0) {
                            ratio = (ratio + dragAmount / containerWidth).coerceIn(0.0001f, 0.9999f)
                        }
                    }
                )
                if (state.activeFile == null) {
                    Box(
                        modifier = Modifier
                            .clip(TextRedactorDefaults.shape)
                            .weight(1f - ratio)
                            .fillMaxSize()
                            .background(TextRedactorDefaults.colors.backgroundColor.copy(0.5f))
                    )
                } else {
                    TextRedactor(
                        text = state.redactorText,
                        modifier = Modifier
                            .weight(1f - ratio),
                        onTextEdited = { text -> component.onEvent(RedactorUiEvent.OnTextEdited(text)) },
                    )
                }
            }

            Slider(
                containerHeight = containerHeight,
                onDrag = { dragAmount ->
                    if (containerHeight > 0) {
                        outputRatio = (outputRatio - dragAmount / containerHeight).coerceIn(0.12f, 0.75f)
                    }
                }
            )
            OutputTerminal(
                modifier = Modifier
                    .padding(horizontal = 4.dp, vertical = 4.dp)
                    .weight(outputRatio)
                    .fillMaxSize(),
                output = state.snepsOutput,
            )
        }
    }

    val parentDir = createFileParentDir
    if (parentDir != null) {
        CreateFileDialog(
            onCreateFile = { filename, isDirectory ->
                component.onEvent(
                    RedactorUiEvent.OnCreateFile(
                        parentDirectory = parentDir,
                        filename = filename,
                        isDirectory = isDirectory,
                    )
                )
            },
            onDismiss = { createFileParentDir = null },
        )
    }
}
