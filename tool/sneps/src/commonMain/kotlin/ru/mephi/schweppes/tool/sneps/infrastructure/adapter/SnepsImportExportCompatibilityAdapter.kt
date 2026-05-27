package ru.mephi.schweppes.tool.sneps.infrastructure.adapter

import kotlinx.serialization.encodeToString
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.Json
import ru.mephi.schweppes.tool.sneps.domain.model.*

class SnepsImportExportCompatibilityAdapter {
    private val json = Json { prettyPrint = true; ignoreUnknownKeys = true; encodeDefaults = true }

    fun exportJson(snapshot: SnepsSnapshot): String = json.encodeToString(snapshot)

    fun importJson(source: String): SnepsSnapshot = json.decodeFromString(source)

    fun exportOutNet(snapshot: SnepsSnapshot): String = buildString {
        appendLine(";;; Kotlin SNePS outnet-compatible textual snapshot")
        appendLine("(resetnet t)")
        snapshot.relations.filterNot { it.system }.forEach { appendLine("(define ${it.name.value})") }
        snapshot.nodes.forEach { node ->
            if (node.outgoing.isNotEmpty()) {
                append("(assert")
                node.outgoing.forEach { (relation, targets) -> append(" ${relation.value} (${targets.joinToString(" ") { it.value }})") }
                appendLine(") ; ${node.id.value}")
            }
        }
        snapshot.facts.forEach { fact -> appendLine("; fact ${fact.render()}") }
    }

    fun importOutNet(source: String): String = source.lineSequence()
        .filter { it.trimStart().startsWith("(") }
        .joinToString("\n")

    fun exportGraphMl(graph: KnowledgeGraph): String = buildString {
        appendLine("<graphml>")
        appendLine("  <graph edgedefault=\"directed\">")
        graph.nodes.forEach { appendLine("    <node id=\"${it.id.xml()}\"><data key=\"label\">${it.label.xml()}</data><data key=\"type\">${it.type.xml()}</data></node>") }
        graph.edges.forEachIndexed { index, edge -> appendLine("    <edge id=\"e$index\" source=\"${edge.from.xml()}\" target=\"${edge.to.xml()}\"><data key=\"label\">${edge.label.xml()}</data></edge>") }
        appendLine("  </graph>")
        appendLine("</graphml>")
    }

    private fun String.xml(): String = replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;")
}
