package ru.mephi.schweppes.tool.sneps.application.service

import ru.mephi.schweppes.tool.sneps.application.mapper.UiGraphMapper
import ru.mephi.schweppes.tool.sneps.domain.model.*
import ru.mephi.schweppes.tool.sneps.dto.*
import ru.mephi.schweppes.tool.sneps.infrastructure.adapter.SnepsImportExportCompatibilityAdapter
import ru.mephi.schweppes.tool.sneps.infrastructure.adapter.SnepsNetSerializer

class SnepsUiFacadeV4(private val engine: SnepsEngine) {
    private val graphMapper = UiGraphMapper()
    private val journal = mutableListOf<InferenceJournalEventDto>()
    private val journalV2 = mutableListOf<InferenceJournalEventV2Dto>()
    private val serializer = SnepsNetSerializer()
    private val importExport = SnepsImportExportCompatibilityAdapter()
    private val snebrService = SnebrFullBeliefRevisionService(engine)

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
        journalV2 += InferenceJournalEventV2Dto(
            type = "COMMAND",
            description = "Executed $language command",
            payload = mapOf("source" to source, "output" to output.joinToString("\n"))
        )
        return output
    }

    fun journal(): InferenceJournalDto = InferenceJournalDto(journal.toList())

    fun replayDemo(script: String): DemoReplayDto = DemoReplayService(SnepsScriptRunner(engine)).replay(script)

    // ---------- Spec extensions (Phase 2) ----------

    /** Execute a SNePSUL source string and return a structured [CommandResultDto]. */
    fun executeSnepsUl(source: String): CommandResultDto {
        val before = engine.snapshot.nodes.map { it.id.value }.toSet()
        val results = FullSnepsUlRunner(engine).run(source)
        val outputs = results.flatMap { it.output }
        val errors = results.flatMap { it.errors }.map {
            DiagnosticMessageDto(reason = it, commandText = source, severity = "ERROR")
        }
        val after = engine.snapshot.nodes.map { it.id.value }.toSet()
        val produced = (after - before).toList()
        val event = InferenceJournalEventV2Dto(
            type = "COMMAND",
            description = "executeSnepsUl",
            nodeIds = produced,
            payload = mapOf("source" to source)
        )
        journalV2 += event
        return CommandResultDto(
            outputs = outputs,
            errors = errors,
            producedNodeIds = produced,
            changedGraph = produced.isNotEmpty(),
            journalEvents = listOf(event)
        )
    }

    /** Execute a SNePSLOG source string and return a structured [CommandResultDto]. */
    fun executeSnepsLog(source: String): CommandResultDto {
        val before = engine.snapshot.nodes.map { it.id.value }.toSet()
        val outputs = try {
            SnepsLogCompatibilityService(engine).execute(source).flatMap { it.output }
        } catch (error: Throwable) {
            return CommandResultDto(
                errors = listOf(DiagnosticMessageDto(reason = error.message ?: "execution failed", commandText = source))
            )
        }
        val after = engine.snapshot.nodes.map { it.id.value }.toSet()
        val produced = (after - before).toList()
        val event = InferenceJournalEventV2Dto(
            type = "COMMAND",
            description = "executeSnepsLog",
            nodeIds = produced,
            payload = mapOf("source" to source)
        )
        journalV2 += event
        return CommandResultDto(
            outputs = outputs,
            producedNodeIds = produced,
            changedGraph = produced.isNotEmpty(),
            journalEvents = listOf(event)
        )
    }

    fun getGraph(): CanvasGraphDto = canvasGraph()

    fun resetNet(resetRelations: Boolean = false) {
        engine.reset(resetRelations)
        journalV2 += InferenceJournalEventV2Dto(type = "COMMAND", description = "resetnet")
    }

    fun exportDot(options: DotExportOptions = DotExportOptions()): String =
        serializer.exportDot(engine.snapshot, options)

    fun exportGraphMl(): String = serializer.exportGraphMl(engine.snapshot)

    fun exportOutnet(): String = serializer.exportOutNet(engine.snapshot)

    fun exportJson(): String = importExport.exportJson(engine.snapshot)

    fun exportSessionReport(): String = importExport.exportSessionReport(engine.snapshot, journalV2.toList())

    fun importDemo(source: String): CommandResultDto = try {
        val result = importExport.importDemo(source, engine)
        CommandResultDto(
            outputs = listOf("Imported demo: ${result.commandsExecuted} commands executed, ${result.nodesAdded} nodes added"),
            changedGraph = result.nodesAdded > 0
        )
    } catch (error: Throwable) {
        CommandResultDto(errors = listOf(DiagnosticMessageDto(reason = error.message ?: "demo import failed")))
    }

    /**
     * Decodes a JSON payload into a snapshot for inspection. The current [SnepsEngine] does not
     * expose a public snapshot-replacement entry point, so this method validates the payload
     * and reports descriptively without mutating engine state.
     */
    fun importJson(json: String): CommandResultDto = try {
        val snapshot = importExport.importJson(json)
        CommandResultDto(
            outputs = listOf("Parsed snapshot with ${snapshot.nodes.size} nodes, ${snapshot.relations.size} relations"),
            changedGraph = false
        )
    } catch (error: Throwable) {
        CommandResultDto(errors = listOf(DiagnosticMessageDto(reason = error.message ?: "import failed")))
    }

    fun getInferenceJournal(): List<InferenceJournalEventV2Dto> = journalV2.toList()

    fun getContexts(): List<ContextDto> = engine.snapshot.contexts.map { ctx ->
        ContextDto(
            id = ctx.name.value,
            name = ctx.name.value,
            hypothesisIds = ctx.hypotheses.map { it.value }
        )
    }

    fun getRelations(): List<RelationDto> = engine.snapshot.relations.map { rel ->
        RelationDto(name = rel.name.value, isPredefined = rel.system)
    }

    fun getFrameDefinitions(): List<FrameDefinitionDto> = engine.snapshot.frames.map { frame ->
        FrameDefinitionDto(
            name = frame.name.value,
            gloss = frame.definition,
            slots = frame.slots.map { FrameSlotDto(name = it.name, required = it.required, valueType = it.domain.value) }
        )
    }

    fun getBeliefRevisionState(): BeliefRevisionStateDto {
        val currentContext = engine.currentContext
        val revisionResult = snebrService.revise(currentContext)
        
        return BeliefRevisionStateDto(
            contradictions = revisionResult.contradictions.map { contradiction ->
                ContradictionDto(
                    id = contradiction.id,
                    positiveAtom = contradiction.positive.render(),
                    negativeAtom = contradiction.negative.render(),
                    positiveSupport = contradiction.positiveSupport?.hypotheses?.map { it.value } ?: emptyList(),
                    negativeSupport = contradiction.negativeSupport?.hypotheses?.map { it.value } ?: emptyList()
                )
            },
            decisions = revisionResult.decisions.map { decision ->
                BeliefRevisionDecisionDto(
                    contradictionId = decision.contradiction.id,
                    candidates = decision.candidates.map { candidate ->
                        CulpritCandidateDto(
                            nodeId = candidate.hypothesis.value,
                            score = candidate.score,
                            reasons = candidate.reasons
                        )
                    },
                    selectedCandidate = decision.selected?.let { candidate ->
                        CulpritCandidateDto(
                            nodeId = candidate.hypothesis.value,
                            score = candidate.score,
                            reasons = candidate.reasons
                        )
                    },
                    action = when (decision.action) {
                        is BeliefRevisionAction.RemoveHypothesis -> "REMOVE_HYPOTHESIS"
                        BeliefRevisionAction.KeepAndWarn -> "KEEP_AND_WARN"
                    }
                )
            },
            restrictions = revisionResult.restrictions.map { restriction ->
                RestrictionSetDto(
                    id = restriction.id,
                    forbiddenHypotheses = restriction.forbiddenHypotheses.map { it.value },
                    reason = restriction.reason
                )
            }
        )
    }

    fun selectCulprit(nodeId: String): CommandResultDto {
        val currentContext = engine.currentContext
        snebrService.removeCulprit(NodeId(nodeId), currentContext)
        val event = InferenceJournalEventV2Dto(
            type = "CULPRIT_SELECTED",
            description = "Selected culprit $nodeId",
            nodeIds = listOf(nodeId)
        )
        journalV2 += event
        return CommandResultDto(
            outputs = listOf("Removed culprit $nodeId from context $currentContext"),
            producedNodeIds = emptyList(),
            changedGraph = true,
            journalEvents = listOf(event)
        )
    }

    fun addBaseNode(name: String): CommandResultDto {
        engine.registerConcept(name, name)
        return CommandResultDto(outputs = listOf("Base node $name registered"), changedGraph = true)
    }

    fun addRelation(name: String, description: String = ""): CommandResultDto {
        engine.defineRelation(name, description)
        return CommandResultDto(outputs = listOf("Relation $name defined"))
    }

    fun addMolecularNode(wires: Map<String, Set<String>>): CommandResultDto {
        val node = engine.build(wires)
        return CommandResultDto(
            outputs = listOf(node.id.value),
            producedNodeIds = listOf(node.id.value),
            changedGraph = true
        )
    }

    fun addRule(rule: Rule): CommandResultDto {
        engine.addRule(rule)
        return CommandResultDto(outputs = listOf("Rule ${rule.id} added"))
    }

    fun loadDemo(script: String): DemoReplayDto = replayDemo(script)

    fun replayDemoStep(script: String, stepIndex: Int): DemoReplayStepDto? {
        val replay = replayDemo(script)
        return replay.steps.getOrNull(stepIndex)
    }

    fun parseNaturalLanguage(input: String): ParseResult {
        val parser = GatnParser(GatnParser.defaultMiniGrammar())
        val result = parser.parse(input)
        return ParseResult(
            success = result.success,
            tree = result.tree?.let { parseTreeToDto(it) },
            remainingTokens = result.remainingTokens,
            trace = result.trace
        )
    }

    fun generateSurface(nodeId: String): String {
        val node = engine.snapshot.nodes.firstOrNull { it.id.value == nodeId }
        return node?.displayName ?: "Unknown node $nodeId"
    }

    private fun parseTreeToDto(node: GatnParseNode): ParseTreeDto = ParseTreeDto(
        symbol = node.symbol,
        token = node.token,
        children = node.children.map { parseTreeToDto(it) },
        semantics = node.semantics?.render()
    )
}

enum class CommandLanguage {
    SNePSUL,
    SNePSLOG
}

@Serializable
data class ParseResult(
    val success: Boolean,
    val tree: ParseTreeDto?,
    val remainingTokens: List<String>,
    val trace: List<String>
)

@Serializable
data class ParseTreeDto(
    val symbol: String,
    val token: String? = null,
    val children: List<ParseTreeDto> = emptyList(),
    val semantics: String? = null
)
