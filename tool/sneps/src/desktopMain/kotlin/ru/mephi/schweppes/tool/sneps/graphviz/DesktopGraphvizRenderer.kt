package ru.mephi.schweppes.tool.sneps.graphviz

import guru.nidi.graphviz.engine.Format
import guru.nidi.graphviz.engine.Graphviz
import guru.nidi.graphviz.parse.Parser
import java.io.ByteArrayOutputStream

internal actual class GraphvizRenderer actual constructor() {
    actual fun renderPng(dot: String): GraphvizRenderResult =
        runCatching {
            val output = ByteArrayOutputStream()
            val graph = Parser().read(dot)
            Graphviz.fromGraph(graph)
                .render(Format.PNG)
                .toOutputStream(output)
            GraphvizRenderResult.Success(output.toByteArray())
        }.getOrElse { error ->
            GraphvizRenderResult.Error(error.message ?: "Graphviz render error")
        }
}
