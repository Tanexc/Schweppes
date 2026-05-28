package ru.mephi.schweppes.feature.snepsworkbench

import com.arkivanov.decompose.ComponentContext
import ru.mephi.schweppes.core.navigation.BaseComponent
import ru.mephi.schweppes.core.navigation.Config
import ru.mephi.schweppes.tool.sneps.application.service.CommandLanguage
import ru.mephi.schweppes.tool.sneps.application.service.LmsKnowledgeBaseFactory
import ru.mephi.schweppes.tool.sneps.application.service.SnepsEngine
import ru.mephi.schweppes.tool.sneps.application.service.SnepsUiFacadeV4
import ru.mephi.schweppes.tool.sneps.dto.CanvasGraphDto
import ru.mephi.schweppes.tool.sneps.dto.InferenceJournalEventDto
import ru.mephi.schweppes.tool.sneps.dto.NodeInspectorDto
import ru.mephi.schweppes.tool.sneps.infrastructure.adapter.SnepsNetSerializer

class SnepsWorkbenchComponent(
    componentContext: ComponentContext,
    onNavigate: (Config) -> Unit,
    onBack: () -> Unit,
) : BaseComponent(componentContext, onNavigate, onBack) {

    private val engine: SnepsEngine = SnepsEngine()
    private val facade: SnepsUiFacadeV4 = SnepsUiFacadeV4(engine)
    private val serializer = SnepsNetSerializer()

    init {
        LmsKnowledgeBaseFactory.fill(engine)
    }

    fun graph(): CanvasGraphDto = facade.canvasGraph()

    fun inspect(id: String): NodeInspectorDto = facade.inspectNode(id)

    fun submit(source: String, language: CommandLanguage): List<String> =
        facade.submitCommand(source, language)

    fun journal(): List<InferenceJournalEventDto> = facade.journal().events

    fun resetToLmsDemo() {
        LmsKnowledgeBaseFactory.fill(engine)
    }

    fun resetEmpty() {
        engine.reset(resetRelations = true)
    }

    fun exportJson(): String = serializer.exportJson(engine.snapshot)

    fun exportOutNet(): String = serializer.exportOutNet(engine.snapshot)

    fun exportDot(): String = engine.exportGraph().toDot()
}
