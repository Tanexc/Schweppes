package ru.mephi.schweppes.tool.sneps.domain.model

import kotlinx.serialization.Serializable

@Serializable
data class KnowledgeGraph(
    val nodes: List<KnowledgeGraphNode>,
    val edges: List<KnowledgeGraphEdge>
) {
    fun toDot(): String = buildString {
        appendLine("digraph SNePS {")
        appendLine("  rankdir=LR;")
        appendLine("  graph [fontname=\"Arial\"];")
        appendLine("  node [shape=box, style=rounded, fontname=\"Arial\"];")
        appendLine("  edge [fontname=\"Arial\"];")
        nodes.forEach { node ->
            appendLine("  \"${node.id.escapeDot()}\" [label=\"${node.label.escapeDot()}\", shape=${node.shape}];")
        }
        edges.forEach { edge ->
            appendLine("  \"${edge.from.escapeDot()}\" -> \"${edge.to.escapeDot()}\" [label=\"${edge.label.escapeDot()}\"];" )
        }
        appendLine("}")
    }

    private fun String.escapeDot(): String = replace("\\", "\\\\").replace("\"", "\\\"")
}

@Serializable
data class KnowledgeGraphNode(
    val id: String,
    val label: String,
    val type: String,
    val shape: String = when (type) {
        "concept" -> "ellipse"
        "individual" -> "box"
        "frame" -> "component"
        "frame-instance" -> "diamond"
        "molecular" -> "box"
        else -> "box"
    }
)

@Serializable
data class KnowledgeGraphEdge(
    val from: String,
    val to: String,
    val label: String
)
