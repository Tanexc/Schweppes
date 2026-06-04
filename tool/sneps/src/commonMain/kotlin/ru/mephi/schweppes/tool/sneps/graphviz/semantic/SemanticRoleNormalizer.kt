package ru.mephi.schweppes.tool.sneps.graphviz.semantic

internal class SemanticRoleNormalizer {
    fun normalize(graph: SemanticGraph): SemanticGraph {
        val nodes = graph.nodes.associateByTo(linkedMapOf(), SemanticNode::id)
        val normalizedEdges = mutableListOf<SemanticEdge>()
        val diagnostics = graph.diagnostics.toMutableList()
        val variableBySemanticKey = linkedMapOf<String, String>()
        val usedVariableLabels = nodes.values
            .filter { node -> node.type == SemanticNodeType.VARIABLE }
            .map(SemanticNode::label)
            .toMutableSet()

        fun ensureConcept(target: SemanticNode): SemanticNode {
            if (target.type == SemanticNodeType.CONCEPT) return target

            val conceptId = conceptId(target.label)
            return nodes.getOrPut(conceptId) {
                SemanticNode(
                    id = conceptId,
                    label = target.label,
                    type = SemanticNodeType.CONCEPT,
                    originalKey = target.originalKey ?: target.label,
                    tooltip = target.tooltip,
                )
            }
        }

        fun ensureVariable(edge: SemanticEdge, target: SemanticNode): SemanticNode {
            val semanticKey = edge.originalTargetKey ?: target.originalKey ?: target.label
            val existingVariableId = variableBySemanticKey[semanticKey]
            if (existingVariableId != null) return nodes.getValue(existingVariableId)

            val label = nextVariableLabel(edge.label, usedVariableLabels)
            usedVariableLabels += label

            val variableId = "variable:$label"
            val variable = SemanticNode(
                id = variableId,
                label = label,
                type = SemanticNodeType.VARIABLE,
                originalKey = semanticKey,
            )
            nodes[variableId] = variable
            variableBySemanticKey[semanticKey] = variableId
            return variable
        }

        graph.edges.forEach { edge ->
            val target = nodes[edge.target]
            if (!edge.requiresRoleVariableNormalization(target)) {
                normalizedEdges += edge
                return@forEach
            }

            if (target == null) {
                diagnostics += SemanticDiagnostic(
                    severity = SemanticDiagnosticSeverity.ERROR,
                    message = "Role ${edge.label} points to missing node ${edge.target}; normalization skipped.",
                )
                normalizedEdges += edge
                return@forEach
            }

            val concept = ensureConcept(target)
            val variable = ensureVariable(edge, target)
            val roleEdge = edge.copy(
                target = variable.id,
                targetPort = null,
                synthetic = true,
            )
            val typingEdge = SemanticEdge(
                source = variable.id,
                target = concept.id,
                type = SemanticEdgeType.TYPING,
                label = "i",
                synthetic = true,
                originalTargetKey = concept.originalKey,
            )

            normalizedEdges += roleEdge
            if (normalizedEdges.none { existing -> existing.sameEndpointAndLabel(typingEdge) }) {
                normalizedEdges += typingEdge
            }

        }

        return SemanticGraph(
            mode = graph.mode,
            nodes = nodes.values.toList(),
            edges = normalizedEdges.distinctBy { edge ->
                listOf(edge.source, edge.target, edge.type.name, edge.label, edge.sourcePort, edge.targetPort).joinToString("|")
            },
            diagnostics = diagnostics,
        )
    }

    private fun SemanticEdge.requiresRoleVariableNormalization(target: SemanticNode?): Boolean =
        type in roleEdgeTypes && (target == null || target.type == SemanticNodeType.CONCEPT)

    private fun SemanticEdge.sameEndpointAndLabel(other: SemanticEdge): Boolean =
        source == other.source &&
            target == other.target &&
            type == other.type &&
            label == other.label

    private fun nextVariableLabel(role: String, used: Set<String>): String {
        preferredVariable(role)?.takeIf { it !in used }?.let { return it }
        variableNames().firstOrNull { it !in used }?.let { return it }

        var index = 1
        while (true) {
            val candidate = "x$index"
            if (candidate !in used) return candidate
            index++
        }
    }

    private fun preferredVariable(role: String): String? =
        when (role.lowercase()) {
            "a1", "arg1" -> "x"
            "a2", "arg2" -> "y"
            "a3", "arg3" -> "z"
            "a4", "arg4" -> "u"
            "ch" -> "x"
            "v" -> "y"
            "r" -> "z"
            else -> null
        }

    private fun variableNames(): Sequence<String> =
        sequenceOf("x", "y", "z", "u", "v", "h", "k") + generateSequence(1) { it + 1 }.map { "x$it" }

    private fun conceptId(label: String): String =
        "concept:${label.lowercase()}"

    companion object {
        private val roleEdgeTypes = setOf(
            SemanticEdgeType.ARGUMENT,
            SemanticEdgeType.CHARACTERISTIC_ROLE,
            SemanticEdgeType.VALUE_ROLE,
            SemanticEdgeType.FRAME_ROLE,
        )
    }
}
