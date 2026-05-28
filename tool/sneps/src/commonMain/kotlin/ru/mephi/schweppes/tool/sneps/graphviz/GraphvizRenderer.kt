package ru.mephi.schweppes.tool.sneps.graphviz

internal sealed interface GraphvizRenderResult {
    data class Success(val pngBytes: ByteArray) : GraphvizRenderResult

    data class Error(val message: String) : GraphvizRenderResult
}

internal expect class GraphvizRenderer() {
    fun renderPng(dot: String): GraphvizRenderResult
}
