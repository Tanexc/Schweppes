package ru.mephi.schweppes.tool.sneps

import ru.mephi.schweppes.tool.sneps.core.SnepsScriptRunner
import ru.mephi.schweppes.tool.sneps.domain.SnepsDotExportResult
import ru.mephi.schweppes.tool.sneps.domain.SnepsPreviewResult
import ru.mephi.schweppes.tool.sneps.domain.toOutputLines
import ru.mephi.schweppes.tool.sneps.graphviz.GraphvizExportMode
import ru.mephi.schweppes.tool.sneps.graphviz.GraphvizRenderResult
import ru.mephi.schweppes.tool.sneps.graphviz.GraphvizRenderer

interface SnepsTool {
    fun runScript(script: String): List<String>

    fun generatePreview(
        script: String,
        mode: GraphvizExportMode = GraphvizExportMode.RAW_INTERNAL,
    ): SnepsPreviewResult

    fun exportDot(
        script: String,
        mode: GraphvizExportMode = GraphvizExportMode.RAW_INTERNAL,
    ): SnepsDotExportResult
}

class DefaultSnepsTool : SnepsTool {
    private val runner = SnepsScriptRunner()

    override fun runScript(script: String): List<String> =
        runner.run(script).toOutputLines()

    override fun generatePreview(script: String, mode: GraphvizExportMode): SnepsPreviewResult {
        val previewRunner = SnepsScriptRunner()
        val executionResult = previewRunner.run(script)
        if (executionResult.errors.isNotEmpty()) {
            return SnepsPreviewResult.Error(executionResult.toOutputLines().joinToString("\n"))
        }

        val export = previewRunner.graphExport(mode)
        return when (val result = GraphvizRenderer().renderPng(export.dot)) {
            is GraphvizRenderResult.Success -> SnepsPreviewResult.Success(result.pngBytes, export.diagnostics)
            is GraphvizRenderResult.Error -> SnepsPreviewResult.Error(result.message, export.diagnostics)
        }
    }

    override fun exportDot(script: String, mode: GraphvizExportMode): SnepsDotExportResult {
        val exportRunner = SnepsScriptRunner()
        val executionResult = exportRunner.run(script)
        if (executionResult.errors.isNotEmpty()) {
            return SnepsDotExportResult.Error(executionResult.toOutputLines().joinToString("\n"))
        }

        val export = exportRunner.graphExport(mode)
        return SnepsDotExportResult.Success(export.dot, export.diagnostics)
    }
}
