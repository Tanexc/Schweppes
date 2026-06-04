package ru.mephi.schweppes.tool.sneps.graphviz.semantic

import ru.mephi.schweppes.tool.sneps.graphviz.GraphvizExportMode

internal enum class SemanticNodeType {
    CONCEPT,
    VARIABLE,
    CONSTANT,
    PREDICATE,
    PROPOSITION,
    LOGICAL_CONNECTIVE,
    QUANTIFIER,
    EVENT_FRAME,
    CHARACTERISTIC_FRAME,
    FUNCTIONAL_FRAME,
    FRAME_INSTANCE,
    ROLE_PORT,
}

internal enum class SemanticEdgeType {
    PRED,
    ARGUMENT,
    TYPING,
    ISA,
    CHARACTERISTIC_ROLE,
    VALUE_ROLE,
    FRAME_ROLE,
    INSTANCE,
    DEFINITION,
    SUPPORT,
    INTERNAL_DEBUG,
}

internal enum class SemanticFrameKind {
    CHARACTERISTIC,
    EVENT,
    FUNCTIONAL,
    UNKNOWN,
}

internal enum class SemanticDiagnosticSeverity {
    WARNING,
    ERROR,
}

internal data class SemanticDiagnostic(
    val severity: SemanticDiagnosticSeverity,
    val message: String,
) {
    fun render(): String =
        "${severity.name}: $message"
}

internal data class SemanticFrameSlot(
    val role: String,
    val values: List<String>,
)

internal data class SemanticNode(
    val id: String,
    val label: String,
    val type: SemanticNodeType,
    val roles: List<String> = emptyList(),
    val frameSlots: List<SemanticFrameSlot> = emptyList(),
    val frameKind: SemanticFrameKind = SemanticFrameKind.UNKNOWN,
    val cluster: String? = null,
    val originalKey: String? = null,
    val tooltip: String? = null,
)

internal data class SemanticEdge(
    val source: String,
    val target: String,
    val type: SemanticEdgeType,
    val label: String,
    val sourcePort: String? = null,
    val targetPort: String? = null,
    val synthetic: Boolean = false,
    val originalTargetKey: String? = null,
)

internal data class SemanticGraph(
    val mode: GraphvizExportMode,
    val nodes: List<SemanticNode>,
    val edges: List<SemanticEdge>,
    val diagnostics: List<SemanticDiagnostic> = emptyList(),
) {
    private val nodesById: Map<String, SemanticNode> = nodes.associateBy(SemanticNode::id)

    fun node(id: String): SemanticNode? =
        nodesById[id]
}

internal class SemanticGraphBuilder(
    private val mode: GraphvizExportMode,
) {
    private val nodes = linkedMapOf<String, SemanticNode>()
    private val edges = mutableListOf<SemanticEdge>()
    private val diagnostics = mutableListOf<SemanticDiagnostic>()
    private var nextPropositionIndex = 1

    fun addNode(node: SemanticNode): SemanticNode {
        val existing = nodes[node.id]
        if (existing == null) {
            nodes[node.id] = node
            return node
        }

        if ((existing.roles.isEmpty() && node.roles.isNotEmpty()) ||
            (existing.frameSlots.isEmpty() && node.frameSlots.isNotEmpty()) ||
            (existing.tooltip.isNullOrBlank() && !node.tooltip.isNullOrBlank())
        ) {
            nodes[node.id] = existing.copy(
                roles = node.roles.ifEmpty { existing.roles },
                frameSlots = node.frameSlots.ifEmpty { existing.frameSlots },
                frameKind = if (node.frameKind != SemanticFrameKind.UNKNOWN) node.frameKind else existing.frameKind,
                cluster = existing.cluster ?: node.cluster,
                originalKey = existing.originalKey ?: node.originalKey,
                tooltip = existing.tooltip ?: node.tooltip,
            )
        }
        return nodes.getValue(node.id)
    }

    fun nextPropositionName(): String =
        "P${nextPropositionIndex++}"

    fun addEdge(edge: SemanticEdge) {
        if (edges.none { existing -> existing.sameAs(edge) }) {
            edges += edge
        }
    }

    fun warn(message: String) {
        diagnostics += SemanticDiagnostic(SemanticDiagnosticSeverity.WARNING, message)
    }

    fun error(message: String) {
        diagnostics += SemanticDiagnostic(SemanticDiagnosticSeverity.ERROR, message)
    }

    fun build(): SemanticGraph =
        SemanticGraph(
            mode = mode,
            nodes = nodes.values.toList(),
            edges = edges.toList(),
            diagnostics = diagnostics.toList(),
        )

    private fun SemanticEdge.sameAs(other: SemanticEdge): Boolean =
        source == other.source &&
            target == other.target &&
            type == other.type &&
            label == other.label &&
            sourcePort == other.sourcePort &&
            targetPort == other.targetPort
}
