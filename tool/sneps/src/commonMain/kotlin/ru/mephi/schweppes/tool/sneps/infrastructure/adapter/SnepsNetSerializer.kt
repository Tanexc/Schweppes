package ru.mephi.schweppes.tool.sneps.infrastructure.adapter

import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import ru.mephi.schweppes.tool.sneps.domain.model.*

class SnepsNetSerializer(
    private val json: Json = Json { prettyPrint = true; ignoreUnknownKeys = true; encodeDefaults = true }
) {
    fun exportJson(snapshot: SnepsSnapshot): String = json.encodeToString(snapshot)

    fun importJson(source: String): SnepsSnapshot = json.decodeFromString(source)

    fun exportOutNet(snapshot: SnepsSnapshot): String = buildString {
        appendLine("; SNePS-Kotlin outnet compatible textual snapshot v${snapshot.version}")
        appendLine("; Generated: ${java.time.Instant.ofEpochMilli(snapshot.timestamp)}")
        appendLine("(resetnet t)")
        
        // Export relations
        snapshot.relations.filterNot { it.system }.forEach { appendLine("(define ${it.name.value})") }
        
        // Export nodes with proper SNePSUL syntax
        snapshot.nodes.forEach { node ->
            when (node.kind) {
                NodeKind.Molecular, NodeKind.Pattern, NodeKind.Act -> {
                    val body = node.outgoing.entries.joinToString(" ") { (relation, targets) ->
                        val value = if (targets.size == 1) targets.first().value else targets.joinToString(prefix = "(", postfix = ")") { it.value }
                        "${relation.value} $value"
                    }
                    if (node.asserted) appendLine("(assert $body)") else appendLine("(build $body)")
                }
                NodeKind.Base -> {
                    if (node.asserted) appendLine("(assert ${node.id.value})") else appendLine("; base node ${node.id.value}")
                }
                else -> appendLine("; ${node.kind} node ${node.id.value}")
            }
        }
        
        // Export concepts and frames
        snapshot.concepts.forEach { concept ->
            appendLine("; concept ${concept.name.value}: ${concept.intensional.definition}")
        }
        
        snapshot.frames.forEach { frame ->
            appendLine("; frame ${frame.name.value}: ${frame.definition}")
        }
        
        // Export path definitions
        snapshot.pathDefinitions.forEach { (relation, path) ->
            appendLine("; path $relation: ${path.render()}")
        }
    }

    fun exportDot(snapshot: SnepsSnapshot, options: DotExportOptions = DotExportOptions()): String = buildString {
        appendLine("digraph SNePSNetwork {")
        appendLine("  rankdir=TB;")
        appendLine("  node [shape=ellipse, style=filled, fillcolor=lightblue];")
        appendLine("  edge [fontsize=10];")
        
        // Export nodes with different styles
        snapshot.nodes.forEach { node ->
            val shape = when (node.kind) {
                NodeKind.Base -> "ellipse"
                NodeKind.Molecular -> "box"
                NodeKind.Variable -> "diamond"
                NodeKind.Pattern -> "box, style=dashed"
                NodeKind.Act -> "box, style=filled, fillcolor=yellow"
                else -> "ellipse"
            }
            val color = if (node.asserted) "black" else "gray"
            appendLine("  \"${node.id.value}\" [label=\"${node.displayName}\", shape=$shape, color=$color];")
        }
        
        // Export edges
        snapshot.nodes.forEach { node ->
            node.outgoing.forEach { (relation, targets) ->
                targets.forEach { target ->
                    val style = if (node.asserted) "solid" else "dashed"
                    appendLine("  \"${node.id.value}\" -> \"${target.value}\" [label=\"${relation.value}\", style=$style];")
                }
            }
        }
        
        appendLine("}")
    }

    fun exportGraphMl(snapshot: SnepsSnapshot): String = buildString {
        appendLine("<?xml version=\"1.0\" encoding=\"UTF-8\"?>")
        appendLine("<graphml xmlns=\"http://graphml.graphdrawing.org/xmlns\">")
        appendLine("  <key id=\"label\" for=\"node\" attr.name=\"label\" attr.type=\"string\"/>")
        appendLine("  <key id=\"type\" for=\"node\" attr.name=\"type\" attr.type=\"string\"/>")
        appendLine("  <key id=\"asserted\" for=\"node\" attr.name=\"asserted\" attr.type=\"boolean\"/>")
        appendLine("  <key id=\"relation\" for=\"edge\" attr.name=\"relation\" attr.type=\"string\"/>")
        appendLine("  <graph id=\"sneps\" edgedefault=\"directed\">")
        
        // Export nodes
        snapshot.nodes.forEach { node ->
            appendLine("    <node id=\"${node.id.value.xmlEscape()}\">")
            appendLine("      <data key=\"label\">${node.displayName.xmlEscape()}</data>")
            appendLine("      <data key=\"type\">${node.kind.name.xmlEscape()}</data>")
            appendLine("      <data key=\"asserted\">${node.asserted}</data>")
            appendLine("    </node>")
        }
        
        // Export edges
        var edgeId = 0
        snapshot.nodes.forEach { node ->
            node.outgoing.forEach { (relation, targets) ->
                targets.forEach { target ->
                    appendLine("    <edge id=\"e${edgeId++}\" source=\"${node.id.value.xmlEscape()}\" target=\"${target.value.xmlEscape()}\">")
                    appendLine("      <data key=\"relation\">${relation.value.xmlEscape()}</data>")
                    appendLine("    </edge>")
                }
            }
        }
        
        appendLine("  </graph>")
        appendLine("</graphml>")
    }

    private fun String.xmlEscape(): String = replace("&", "&")
        .replace("<", "<")
        .replace(">", ">")
        .replace("\"", """)
        .replace("'", "'")
}

@Serializable
data class DotExportOptions(
    val showInferred: Boolean = true,
    val showSupportEdges: Boolean = false,
    val contextFilter: String? = null,
    val nodeStyles: Map<String, String> = emptyMap()
)
