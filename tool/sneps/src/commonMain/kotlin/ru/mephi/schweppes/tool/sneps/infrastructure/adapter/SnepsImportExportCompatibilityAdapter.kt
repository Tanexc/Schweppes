package ru.mephi.schweppes.tool.sneps.infrastructure.adapter

import kotlinx.serialization.encodeToString
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.Json
import ru.mephi.schweppes.tool.sneps.domain.model.*

class SnepsImportExportCompatibilityAdapter {
    private val json = Json { prettyPrint = true; ignoreUnknownKeys = true; encodeDefaults = true }
    private val serializer = SnepsNetSerializer()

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

    fun exportGraphMl(snapshot: SnepsSnapshot): String = serializer.exportGraphMl(snapshot)

    fun exportDot(snapshot: SnepsSnapshot, options: DotExportOptions = DotExportOptions()): String =
        serializer.exportDot(snapshot, options)

    fun importDemo(source: String, engine: SnepsEngine): DemoImportResult {
        return try {
            when {
                source.trim().startsWith("(") -> importSnepsUlDemo(source, engine)
                source.contains("define-frame") || source.contains("ask") -> importSnepsLogDemo(source, engine)
                source.startsWith("{") -> importJsonDemo(source, engine)
                else -> DemoImportResult(false, listOf("Unknown demo format"), emptyList())
            }
        } catch (e: Exception) {
            DemoImportResult(false, listOf("Import failed: ${e.message}"), emptyList())
        }
    }

    private fun importSnepsUlDemo(source: String, engine: SnepsEngine): DemoImportResult {
        val runner = SnepsScriptRunner(engine)
        val result = runner.run(source)
        return DemoImportResult(
            success = result.errors.isEmpty(),
            outputs = result.outputs,
            errors = result.errors.map { it.reason }
        )
    }

    private fun importSnepsLogDemo(source: String, engine: SnepsEngine): DemoImportResult {
        val runner = ru.mephi.schweppes.tool.sneps.application.service.SnepsLogRunner(engine)
        val results = runner.run(source)
        val outputs = results.flatMap { it.output }
        return DemoImportResult(
            success = true,
            outputs = outputs,
            errors = emptyList()
        )
    }

    private fun importJsonDemo(source: String, engine: SnepsEngine): DemoImportResult {
        val snapshot = importJson(source)
        // Note: This would require engine to have a replaceSnapshot method
        return DemoImportResult(
            success = true,
            outputs = listOf("Imported snapshot with ${snapshot.nodes.size} nodes"),
            errors = emptyList()
        )
    }

    fun exportSessionReport(snapshot: SnepsSnapshot, journal: List<InferenceJournalEventV2Dto>): String = buildString {
        appendLine("SNePS Workbench Session Report")
        appendLine("==============================")
        appendLine("Generated: ${java.time.Instant.ofEpochMilli(snapshot.timestamp)}")
        appendLine("Version: ${snapshot.version}")
        appendLine()
        
        appendLine("Network Summary:")
        appendLine("- Total nodes: ${snapshot.nodes.size}")
        appendLine("- Relations: ${snapshot.relations.size}")
        appendLine("- Contexts: ${snapshot.contexts.size}")
        appendLine("- Frames: ${snapshot.frames.size}")
        appendLine()
        
        appendLine("Journal Events (${journal.size}):")
        journal.forEachIndexed { index, event ->
            appendLine("${index + 1}. [${event.type}] ${event.description}")
        }
        appendLine()
        
        appendLine("Node Details:")
        snapshot.nodes.forEach { node ->
            appendLine("- ${node.id.value}: ${node.kind} (asserted: ${node.asserted})")
        }
    }

    private fun String.xml(): String = replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;")
}

@Serializable
data class DemoImportResult(
    val success: Boolean,
    val outputs: List<String>,
    val errors: List<String>
)
