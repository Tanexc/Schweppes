package ru.mephi.schweppes.feature.redactor.di

import com.arkivanov.decompose.ComponentContext
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import ru.mephi.schweppes.core.navigation.BaseComponent
import ru.mephi.schweppes.core.navigation.Config
import ru.mephi.schweppes.domain.repository.CurrentProjectRepository
import ru.mephi.schweppes.domain.model.ProjectFile
import ru.mephi.schweppes.feature.redactor.data.RedactorFileSystem
import ru.mephi.schweppes.feature.redactor.presentation.RedactorUiEvent
import ru.mephi.schweppes.feature.redactor.presentation.RedactorUiState
import ru.mephi.schweppes.tool.sneps.SnepsTool
import ru.mephi.schweppes.tool.sneps.domain.SnepsPreviewResult
import ru.mephi.schweppes.tool.sneps.graphviz.GraphvizExportMode

class RedactorComponent(
    componentContext: ComponentContext,
    onNavigate: (Config) -> Unit,
    onBack: () -> Unit,
    private val currentProjectRepository: CurrentProjectRepository,
    private val fileSystem: RedactorFileSystem,
    private val snepsTool: SnepsTool
) : BaseComponent(componentContext, onNavigate, onBack) {
    private val _state = MutableStateFlow(RedactorUiState())
    val state: StateFlow<RedactorUiState> = _state.asStateFlow()

    init {
        restoreProject()
    }

    fun onEvent(event: RedactorUiEvent) {
        when (event) {
            is RedactorUiEvent.OnCloseFile -> closeFile(event.file)
            is RedactorUiEvent.OnCreateFile -> createFile(event.parentDirectory, event.filename, event.isDirectory)
            is RedactorUiEvent.OnOpenFile -> openFile(event.file)
            is RedactorUiEvent.OnOpenProjectDir -> openProjectDir()
            is RedactorUiEvent.OnSelectFile -> selectFile(event.file)
            is RedactorUiEvent.OnTextEdited -> updateActiveFileText(event.text)
            is RedactorUiEvent.GeneratePreview -> generateSnepsPreview(state.value.redactorText, state.value.graphExportMode)
            is RedactorUiEvent.RunScript -> runSnepsScript(state.value.redactorText)
            is RedactorUiEvent.SelectGraphExportMode -> selectGraphExportMode(event.mode)
        }
    }

    private fun restoreProject() {
        val projectDir = currentProjectRepository.currentProjectDir
            .takeIf(String::isNotBlank)
            ?.let(fileSystem::getFile)
            ?.takeIf(ProjectFile::isDirectory)

        val openedFiles = currentProjectRepository.openedFilesPaths
            .mapNotNull(fileSystem::getFile)
            .filterNot(ProjectFile::isDirectory)

        val activeFile = currentProjectRepository.currentFilePath
            .takeIf(String::isNotBlank)
            ?.let(fileSystem::getFile)
            ?.takeIf { !it.isDirectory }
            ?: openedFiles.firstOrNull()

        _state.value = RedactorUiState(
            projectDir = projectDir,
            activeFile = activeFile,
            openedFiles = openedFiles,
            redactorText = activeFile?.path?.let(fileSystem::readText).orEmpty(),
            snepsOutput = emptyList(),
        )
    }

    private fun openProjectDir() {
        componentScope.launch {
            val projectDir = fileSystem.chooseProjectDir() ?: return@launch
            currentProjectRepository.currentProjectDir = projectDir.path
            currentProjectRepository.currentFilePath = ""
            currentProjectRepository.openedFilesPaths = emptyList()

            _state.value = RedactorUiState(projectDir = projectDir)
        }
    }

    private fun openFile(file: ProjectFile) {
        if (file.isDirectory) return

        val openedFiles = (_state.value.openedFiles + file).distinctBy(ProjectFile::path)
        currentProjectRepository.openedFilesPaths = openedFiles.map(ProjectFile::path)
        currentProjectRepository.currentFilePath = file.path

        _state.update {
            it.copy(
                activeFile = file,
                openedFiles = openedFiles,
                redactorText = fileSystem.readText(file.path),
                graphPreviewPng = null,
                graphPreviewMessage = null,
                graphPreviewDiagnostics = emptyList(),
            )
        }
    }

    private fun selectFile(file: ProjectFile) {
        if (file.isDirectory) return

        currentProjectRepository.currentFilePath = file.path
        _state.update {
            it.copy(
                activeFile = file,
                redactorText = fileSystem.readText(file.path),
                graphPreviewPng = null,
                graphPreviewMessage = null,
                graphPreviewDiagnostics = emptyList(),
            )
        }
    }

    private fun closeFile(file: ProjectFile) {
        val openedFiles = _state.value.openedFiles.filterNot { it.path == file.path }
        val activeFile = when {
            _state.value.activeFile?.path != file.path -> _state.value.activeFile
            else -> openedFiles.lastOrNull()
        }

        currentProjectRepository.openedFilesPaths = openedFiles.map(ProjectFile::path)
        currentProjectRepository.currentFilePath = activeFile?.path.orEmpty()

        _state.update {
            it.copy(
                activeFile = activeFile,
                openedFiles = openedFiles,
                redactorText = activeFile?.path?.let(fileSystem::readText).orEmpty(),
                graphPreviewPng = null,
                graphPreviewMessage = null,
                graphPreviewDiagnostics = emptyList(),
            )
        }
    }

    private fun updateActiveFileText(text: String) {
        val activeFile = _state.value.activeFile ?: return

        fileSystem.writeText(activeFile.path, text)

        _state.update { it.copy(redactorText = text) }
    }

    private fun createFile(parentDirectory: ProjectFile, filename: String, isDirectory: Boolean) {
        val projectDir = _state.value.projectDir ?: return
        if (!parentDirectory.isDirectory) return

        val sanitizedFilename = filename.trim()
        if (sanitizedFilename.isEmpty()) return

        val createdFile = when {
            isDirectory -> fileSystem.createDirectory(parentDirectory.path, sanitizedFilename)
            else -> fileSystem.createFile(parentDirectory.path, sanitizedFilename.withSnepsExtension())
        } ?: return

        val refreshedProjectDir = fileSystem.getFile(projectDir.path)?.takeIf(ProjectFile::isDirectory) ?: projectDir

        _state.update { it.copy(projectDir = refreshedProjectDir) }

        if (!createdFile.isDirectory) {
            openFile(createdFile)
        }
    }

    private fun runSnepsScript(text: String) {
        componentScope.launch {
            val output = runCatching {
                snepsTool.runScript(text)
            }.fold(
                onSuccess = { result -> result },
                onFailure = { error ->
                    listOf("Error: ${error.message.orEmpty()}")
                },
            )

            _state.update { it.copy(snepsOutput = output) }
        }
    }

    private fun selectGraphExportMode(mode: GraphvizExportMode) {
        _state.update {
            it.copy(
                graphExportMode = mode,
                graphPreviewPng = null,
                graphPreviewMessage = null,
                graphPreviewDiagnostics = emptyList(),
            )
        }
    }

    private fun generateSnepsPreview(text: String, mode: GraphvizExportMode) {
        componentScope.launch {
            _state.update {
                it.copy(
                    isGraphPreviewLoading = true,
                    graphPreviewMessage = null,
                    graphPreviewDiagnostics = emptyList(),
                )
            }

            val result = runCatching {
                snepsTool.generatePreview(text, mode)
            }.getOrElse { error ->
                SnepsPreviewResult.Error(error.message.orEmpty())
            }

            _state.update {
                when (result) {
                    is SnepsPreviewResult.Success -> it.copy(
                        graphPreviewPng = result.pngBytes,
                        graphPreviewMessage = null,
                        graphPreviewDiagnostics = result.diagnostics.onlyGraphPreviewErrors(),
                        snepsOutput = it.snepsOutput.withGraphPreviewDiagnostics(result.diagnostics),
                        isGraphPreviewLoading = false,
                    )
                    is SnepsPreviewResult.Error -> it.copy(
                        graphPreviewPng = null,
                        graphPreviewMessage = result.message,
                        graphPreviewDiagnostics = result.diagnostics.onlyGraphPreviewErrors(),
                        snepsOutput = it.snepsOutput.withGraphPreviewDiagnostics(result.diagnostics),
                        isGraphPreviewLoading = false,
                    )
                }
            }
        }
    }

    private fun List<String>.onlyGraphPreviewErrors(): List<String> =
        filter { diagnostic -> diagnostic.startsWith("ERROR:", ignoreCase = true) }

    private fun List<String>.withGraphPreviewDiagnostics(diagnostics: List<String>): List<String> =
        if (diagnostics.isEmpty()) {
            this
        } else {
            this + diagnostics.map { diagnostic -> "Graph preview: $diagnostic" }
        }

    private fun String.withSnepsExtension(): String =
        if (endsWith(".sneps")) this else "$this.sneps"
}
