package ru.mephi.schweppes.tool.sneps.application.service

import ru.mephi.schweppes.tool.sneps.application.mapper.UiGraphMapper
import ru.mephi.schweppes.tool.sneps.domain.model.*
import ru.mephi.schweppes.tool.sneps.dto.*

class SnepsUiFacadeV4(private val engine: SnepsEngine) {
    private val graphMapper = UiGraphMapper()
    private val journal = mutableListOf<InferenceJournalEventDto>()

    fun canvasGraph(): CanvasGraphDto = graphMapper.toCanvas(engine.exportGraph())

    fun inspectNode(id: String): NodeInspectorDto {
        val snapshot = engine.snapshot
        val node = snapshot.nodes.firstOrNull { it.id.value == id }
        val incoming = snapshot.nodes.flatMap { source ->
            source.outgoing.flatMap { (relation, targets) -> targets.filter { it.value == id }.map { relation.value to source.id.value } }
        }.groupBy({ it.first }, { it.second })
        return NodeInspectorDto(
            id = id,
            label = node?.displayName ?: id,
            kind = node?.kind?.name ?: "virtual",
            asserted = node?.asserted ?: false,
            outgoing = node?.outgoing?.mapKeys { it.key.value }?.mapValues { it.value.map { target -> target.value } } ?: emptyMap(),
            incoming = incoming,
            supports = node?.support?.map { it.value }.orEmpty()
        )
    }

    fun frameEditor(name: String): FrameEditorDto? = engine.snapshot.frames.firstOrNull { it.name.value == name }?.let { frame ->
        FrameEditorDto(
            name = frame.name.value,
            definition = frame.definition,
            slots = frame.slots.map { FrameSlotEditorDto(it.name, it.domain.value, it.required, it.many) }
        )
    }

    fun submitCommand(source: String, language: CommandLanguage = CommandLanguage.SNePSUL): List<String> {
        val output = when (language) {
            CommandLanguage.SNePSUL -> FullSnepsUlRunner(engine).run(source).flatMap { it.output + it.errors }
            CommandLanguage.SNePSLOG -> SnepsLogCompatibilityService(engine).execute(source).flatMap { it.output }
        }
        journal += InferenceJournalEventDto("command", "Executed $language command", mapOf("source" to source, "output" to output.joinToString("\n")))
        return output
    }

    fun journal(): InferenceJournalDto = InferenceJournalDto(journal.toList())

    fun replayDemo(script: String): DemoReplayDto = DemoReplayService(SnepsScriptRunner(engine)).replay(script)
}

enum class CommandLanguage {
    SNePSUL,
    SNePSLOG
}
