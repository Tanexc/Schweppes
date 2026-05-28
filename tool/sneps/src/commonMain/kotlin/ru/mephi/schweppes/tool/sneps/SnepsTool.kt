package ru.mephi.schweppes.tool.sneps

import ru.mephi.schweppes.tool.sneps.core.SnepsScriptRunner
import ru.mephi.schweppes.tool.sneps.domain.SnepsPreviewResult
import ru.mephi.schweppes.tool.sneps.domain.toOutputLines
import ru.mephi.schweppes.tool.sneps.graphviz.GraphvizRenderResult
import ru.mephi.schweppes.tool.sneps.graphviz.GraphvizRenderer

interface SnepsTool {
    fun runScript(script: String): List<String>

    fun generatePreview(script: String): SnepsPreviewResult
}

class DefaultSnepsTool : SnepsTool {
    private val runner = SnepsScriptRunner()

    override fun runScript(script: String): List<String> =
        runner.run(script).toOutputLines()

    override fun generatePreview(script: String): SnepsPreviewResult {
        val previewRunner = SnepsScriptRunner()
        val executionResult = previewRunner.run(script)
        if (executionResult.errors.isNotEmpty()) {
            return SnepsPreviewResult.Error(executionResult.toOutputLines().joinToString("\n"))
        }

        return when (val result = GraphvizRenderer().renderPng(previewRunner.graphDot())) {
            is GraphvizRenderResult.Success -> SnepsPreviewResult.Success(result.pngBytes)
            is GraphvizRenderResult.Error -> SnepsPreviewResult.Error(result.message)
        }
    }
}
