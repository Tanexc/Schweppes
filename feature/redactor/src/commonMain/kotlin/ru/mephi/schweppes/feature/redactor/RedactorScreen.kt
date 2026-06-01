package ru.mephi.schweppes.feature.redactor

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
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
import org.jetbrains.compose.resources.painterResource
import ru.mephi.schweppes.domain.model.ProjectFile
import ru.mephi.schweppes.feature.redactor.di.RedactorComponent
import ru.mephi.schweppes.feature.redactor.presentation.RedactorUiEvent
import ru.mephi.schweppes.feature.redactor.ui.CreateFileDialog
import ru.mephi.schweppes.feature.redactor.ui.FileTree
import ru.mephi.schweppes.feature.redactor.ui.GraphPreviewPanel
import ru.mephi.schweppes.feature.redactor.ui.OutputTerminal
import ru.mephi.schweppes.feature.redactor.ui.Slider
import ru.mephi.schweppes.feature.redactor.ui.ToolBar
import ru.mephi.schweppes.feature.redactor.ui.textredactor.TextRedactor
import ru.mephi.schweppes.feature.redactor.ui.textredactor.TextRedactorDefaults
import schweppes.feature.redactor.generated.resources.Res
import schweppes.feature.redactor.generated.resources.visible
import schweppes.feature.redactor.generated.resources.visible_off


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
        var fileTreeRatio by remember { mutableStateOf(0.2f) }
        var graphPreviewRatio by remember { mutableStateOf(0.26f) }
        var outputRatio by remember { mutableStateOf(0.28f) }
        val maxGraphPreviewRatio = (0.86f - fileTreeRatio).coerceAtLeast(0.12f)
        val safeGraphPreviewRatio = graphPreviewRatio.coerceIn(0.12f, maxGraphPreviewRatio)
        val redactorRatio = (1f - fileTreeRatio - safeGraphPreviewRatio).coerceAtLeast(0.12f)
        var showGraphBlock by remember { mutableStateOf(false) }
        ToolBar(
            onOpenProjectDir = { component.onEvent(RedactorUiEvent.OnOpenProjectDir) },
            onRunScript = { component.onEvent(RedactorUiEvent.RunScript) },
            onGeneratePreview = { component.onEvent(RedactorUiEvent.GeneratePreview) },
            onSelectGraphExportMode = { mode -> component.onEvent(RedactorUiEvent.SelectGraphExportMode(mode)) },
            onSelectFile = { file -> component.onEvent(RedactorUiEvent.OnSelectFile(file)) },
            onCloseFile = { file -> component.onEvent(RedactorUiEvent.OnCloseFile(file)) },
            openedFiles = state.openedFiles,
            activeFile = state.activeFile,
            selectedGraphExportMode = state.graphExportMode,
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
                        .weight(fileTreeRatio),
                    onNewFileInDirectory = { directory -> createFileParentDir = directory },
                )
                Slider(
                    containerWidth = containerWidth,
                    onDrag = { dragAmount ->
                        if (containerWidth > 0) {
                            fileTreeRatio =
                                (fileTreeRatio + dragAmount / containerWidth).coerceIn(0.08f, 0.5f)
                        }
                    }
                )
                if (state.activeFile == null) {
                    Box(
                        modifier = Modifier
                            .clip(TextRedactorDefaults.shape)
                            .weight(redactorRatio)
                            .fillMaxSize()
                            .background(TextRedactorDefaults.colors.backgroundColor.copy(0.5f))
                    )
                } else {
                    TextRedactor(
                        text = state.redactorText,
                        modifier = Modifier
                            .weight(redactorRatio),
                        onTextEdited = { text -> component.onEvent(RedactorUiEvent.OnTextEdited(text)) },
                    )
                }
                if (showGraphBlock) {
                    Slider(
                        containerWidth = containerWidth,
                        onDrag = { dragAmount ->
                            if (containerWidth > 0) {
                                graphPreviewRatio =
                                    (graphPreviewRatio - dragAmount / containerWidth)
                                        .coerceIn(0.12f, maxGraphPreviewRatio)
                            }
                        }
                    )
                    GraphPreviewPanel(
                        pngBytes = state.graphPreviewPng,
                        message = state.graphPreviewMessage,
                        diagnostics = state.graphPreviewDiagnostics,
                        isLoading = state.isGraphPreviewLoading,
                        modifier = Modifier
                            .weight(safeGraphPreviewRatio)
                            .fillMaxSize(),
                    )
                }
                Spacer(Modifier.size(4.dp))
                Column(
                    modifier = Modifier,
                    verticalArrangement = Arrangement.Top
                ) {
                    IconButton(
                        colors = IconButtonDefaults.iconButtonColors(containerColor = MaterialTheme.colorScheme.secondary),
                        modifier = Modifier.size(32.dp),
                        shape = RoundedCornerShape(8.dp),
                        onClick = { showGraphBlock = !showGraphBlock },
                    ) {
                        Icon(
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(16.dp),
                            painter = if (!showGraphBlock) {
                                painterResource(Res.drawable.visible)
                            } else {
                                painterResource(Res.drawable.visible_off)
                            },
                            contentDescription = "Launch",
                        )
                    }
                }
            }

            Slider(
                containerHeight = containerHeight,
                onDrag = { dragAmount ->
                    if (containerHeight > 0) {
                        outputRatio =
                            (outputRatio - dragAmount / containerHeight).coerceIn(0.07f, 0.99f)
                    }
                }
            )
            OutputTerminal(
                modifier = Modifier
                    .padding(horizontal = 4.dp, vertical = 4.dp)
                    .weight(outputRatio)
                    .fillMaxSize(),
                output = state.snepsOutput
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
