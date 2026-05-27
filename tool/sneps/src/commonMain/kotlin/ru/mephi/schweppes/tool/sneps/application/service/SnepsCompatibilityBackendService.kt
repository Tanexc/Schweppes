package ru.mephi.schweppes.tool.sneps.application.service

import ru.mephi.schweppes.tool.sneps.domain.model.*
import ru.mephi.schweppes.tool.sneps.dto.*
import ru.mephi.schweppes.tool.sneps.infrastructure.adapter.SnepsImportExportCompatibilityAdapter

interface SnepsCompatibilityBackendService {
    fun executeSnepsUl(source: String): List<SnepsUlExecutionResult>
    fun executeSnepsLog(source: String): List<SnepsLogExecutionResult>
    fun runDemoCorpus(demos: Map<String, String>): CompatibilityReport
    fun nodeInspector(id: String): NodeInspectorDto
    fun frameEditor(name: String): FrameEditorDto?
    fun inferenceJournal(): InferenceJournalDto
    fun exportGraphMl(): String
    fun importJsonSnapshot(source: String): SnepsSnapshot
    fun featureCoverage(): List<FeatureCoverageItem>
}

class DefaultSnepsCompatibilityBackendService(
    private val engine: SnepsEngine = SnepsEngine()
) : SnepsCompatibilityBackendService {
    private val importExport = SnepsImportExportCompatibilityAdapter()
    private val ui = SnepsUiFacadeV4(engine)

    override fun executeSnepsUl(source: String): List<SnepsUlExecutionResult> = FullSnepsUlRunner(engine).run(source)

    override fun executeSnepsLog(source: String): List<SnepsLogExecutionResult> = SnepsLogCompatibilityService(engine).execute(source)

    override fun runDemoCorpus(demos: Map<String, String>): CompatibilityReport = DemoCompatibilityCorpusRunner { SnepsEngine() }.run(demos)

    override fun nodeInspector(id: String): NodeInspectorDto = ui.inspectNode(id)

    override fun frameEditor(name: String): FrameEditorDto? = ui.frameEditor(name)

    override fun inferenceJournal(): InferenceJournalDto = ui.journal()

    override fun exportGraphMl(): String = importExport.exportGraphMl(engine.exportGraph())

    override fun importJsonSnapshot(source: String): SnepsSnapshot = importExport.importJson(source)

    override fun featureCoverage(): List<FeatureCoverageItem> = FeatureCoverageCatalog.current()
}
