package ru.mephi.schweppes.tool.sneps.application.mapper

import ru.mephi.schweppes.tool.sneps.domain.model.KnowledgeGraph
import ru.mephi.schweppes.tool.sneps.domain.model.SemanticNode
import ru.mephi.schweppes.tool.sneps.dto.*

class UiGraphMapper {
    fun toCanvas(graph: KnowledgeGraph): CanvasGraphDto = CanvasGraphDto(
        nodes = graph.nodes.map { CanvasNodeDto(it.id, it.label, it.type) },
        edges = graph.edges.mapIndexed { index, edge -> CanvasEdgeDto("e$index", edge.from, edge.to, edge.label) }
    )

    fun toInspector(node: SemanticNode, incoming: Map<String, List<String>> = emptyMap()): NodeInspectorDto = NodeInspectorDto(
        id = node.id.value,
        label = node.displayName,
        kind = node.kind.name,
        asserted = node.asserted,
        outgoing = node.outgoing.mapKeys { it.key.value }.mapValues { entry -> entry.value.map { it.value } },
        incoming = incoming,
        supports = node.support.map { it.value }
    )
}
