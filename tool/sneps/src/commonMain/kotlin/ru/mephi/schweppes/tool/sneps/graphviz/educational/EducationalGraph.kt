package ru.mephi.schweppes.tool.sneps.graphviz.educational

import ru.mephi.schweppes.tool.sneps.graphviz.GraphvizExportMode

internal enum class EducationalNodeType {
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

internal enum class EducationalEdgeType {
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

internal enum class EducationalFrameKind {
    CHARACTERISTIC,
    EVENT,
    FUNCTIONAL,
    UNKNOWN,
}

internal enum class EducationalDiagnosticSeverity {
    WARNING,
    ERROR,
}

internal data class EducationalDiagnostic(
    val severity: EducationalDiagnosticSeverity,
    val message: String,
) {
    fun render(): String =
        "${severity.name}: $message"
}

internal data class EducationalFrameSlot(
    val role: String,
    val values: List<String>,
)

internal data class EducationalNode(
    val id: String,
    val label: String,
    val type: EducationalNodeType,
    val roles: List<String> = emptyList(),
    val frameSlots: List<EducationalFrameSlot> = emptyList(),
    val frameKind: EducationalFrameKind = EducationalFrameKind.UNKNOWN,
    val cluster: String? = null,
    val originalKey: String? = null,
    val tooltip: String? = null,
)

internal data class EducationalEdge(
    val source: String,
    val target: String,
    val type: EducationalEdgeType,
    val label: String,
    val sourcePort: String? = null,
    val targetPort: String? = null,
    val synthetic: Boolean = false,
    val originalTargetKey: String? = null,
)

internal data class EducationalGraph(
    val mode: GraphvizExportMode,
    val nodes: List<EducationalNode>,
    val edges: List<EducationalEdge>,
    val diagnostics: List<EducationalDiagnostic> = emptyList(),
) {
    private val nodesById: Map<String, EducationalNode> = nodes.associateBy(EducationalNode::id)

    fun node(id: String): EducationalNode? =
        nodesById[id]
}

internal class EducationalGraphBuilder(
    private val mode: GraphvizExportMode,
) {
    private val nodes = linkedMapOf<String, EducationalNode>()
    private val edges = mutableListOf<EducationalEdge>()
    private val diagnostics = mutableListOf<EducationalDiagnostic>()
    private var nextPropositionIndex = 1

    fun addNode(node: EducationalNode): EducationalNode {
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
                frameKind = if (node.frameKind != EducationalFrameKind.UNKNOWN) node.frameKind else existing.frameKind,
                cluster = existing.cluster ?: node.cluster,
                originalKey = existing.originalKey ?: node.originalKey,
                tooltip = existing.tooltip ?: node.tooltip,
            )
        }
        return nodes.getValue(node.id)
    }

    fun nextPropositionName(): String =
        "P${nextPropositionIndex++}"

    fun addEdge(edge: EducationalEdge) {
        if (edges.none { existing -> existing.sameAs(edge) }) {
            edges += edge
        }
    }

    fun warn(message: String) {
        diagnostics += EducationalDiagnostic(EducationalDiagnosticSeverity.WARNING, message)
    }

    fun error(message: String) {
        diagnostics += EducationalDiagnostic(EducationalDiagnosticSeverity.ERROR, message)
    }

    fun build(): EducationalGraph =
        EducationalGraph(
            mode = mode,
            nodes = nodes.values.toList(),
            edges = edges.toList(),
            diagnostics = diagnostics.toList(),
        )

    private fun EducationalEdge.sameAs(other: EducationalEdge): Boolean =
        source == other.source &&
            target == other.target &&
            type == other.type &&
            label == other.label &&
            sourcePort == other.sourcePort &&
            targetPort == other.targetPort
}
