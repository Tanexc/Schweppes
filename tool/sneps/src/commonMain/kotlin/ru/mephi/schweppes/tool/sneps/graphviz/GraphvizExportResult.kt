package ru.mephi.schweppes.tool.sneps.graphviz

data class GraphvizExportResult(
    val dot: String,
    val diagnostics: List<String> = emptyList(),
)
