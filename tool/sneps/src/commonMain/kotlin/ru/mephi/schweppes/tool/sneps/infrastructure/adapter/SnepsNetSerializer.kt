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
        appendLine("; SNePS-Kotlin outnet compatible textual snapshot")
        appendLine("(resetnet t)")
        snapshot.relations.filterNot { it.system }.forEach { appendLine("(define ${it.name.value})") }
        snapshot.nodes.filter { it.kind == NodeKind.Molecular || it.kind == NodeKind.Pattern || it.kind == NodeKind.Act }.forEach { node ->
            val body = node.outgoing.entries.joinToString(" ") { (relation, targets) ->
                val value = if (targets.size == 1) targets.first().value else targets.joinToString(prefix = "(", postfix = ")") { it.value }
                "${relation.value} $value"
            }
            if (node.asserted) appendLine("(assert $body)") else appendLine("; build $body")
        }
        snapshot.concepts.forEach { concept ->
            appendLine("; concept ${concept.name.value}: ${concept.intensional.definition}")
        }
        snapshot.facts.forEach { fact -> appendLine("; fact ${fact.render()}") }
    }
}
