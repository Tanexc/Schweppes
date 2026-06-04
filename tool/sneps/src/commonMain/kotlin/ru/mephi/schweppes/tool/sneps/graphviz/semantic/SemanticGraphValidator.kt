package ru.mephi.schweppes.tool.sneps.graphviz.semantic

import ru.mephi.schweppes.tool.sneps.graphviz.GraphvizExportMode

internal class SemanticGraphValidator {
    fun validate(graph: SemanticGraph): List<SemanticDiagnostic> {
        val diagnostics = mutableListOf<SemanticDiagnostic>()
        val nodes = graph.nodes.associateBy(SemanticNode::id)

        diagnostics += validateCommonRules(graph, nodes)

        when (graph.mode) {
            GraphvizExportMode.SEMANTIC_FULL -> diagnostics += validateSemanticFull(graph, nodes)
            GraphvizExportMode.SEMANTIC_SHORT -> diagnostics += validateSemanticShort(graph, nodes)
            GraphvizExportMode.FRAME_MODEL -> diagnostics += validateFrameModel(graph, nodes)
            GraphvizExportMode.RAW_INTERNAL -> Unit
        }

        return diagnostics
    }

    private fun validateCommonRules(
        graph: SemanticGraph,
        nodes: Map<String, SemanticNode>,
    ): List<SemanticDiagnostic> {
        val diagnostics = mutableListOf<SemanticDiagnostic>()

        graph.edges.filter { edge -> edge.type in roleEdgeTypes }.forEach { edge ->
            val target = nodes[edge.target]
            if (target == null) {
                diagnostics += error("Role ${edge.label} points to missing node ${edge.target}.")
            } else if (target.type == SemanticNodeType.CONCEPT) {
                diagnostics += error("Role ${edge.label} must point to a variable or constant, not to concept ${target.label}.")
            }
        }

        graph.edges.filter { edge -> edge.type == SemanticEdgeType.ISA }.forEach { edge ->
            val source = nodes[edge.source]
            val target = nodes[edge.target]
            if (source?.type != SemanticNodeType.CONCEPT || target?.type != SemanticNodeType.CONCEPT) {
                diagnostics += error("ISA must connect concepts only: ${source?.label.orEmpty()} -> ${target?.label.orEmpty()}.")
            }
        }

        graph.nodes.filter { node -> node.type == SemanticNodeType.VARIABLE }.forEach { variable ->
            val hasTyping = graph.edges.any { edge ->
                edge.source == variable.id &&
                    edge.type == SemanticEdgeType.TYPING &&
                    edge.label.equals("i", ignoreCase = true) &&
                    nodes[edge.target]?.type == SemanticNodeType.CONCEPT
            }
            if (!hasTyping) {
                diagnostics += error("Variable ${variable.label} has no typing edge i to a concept.")
            }
        }

        graph.edges.filter { edge -> edge.type == SemanticEdgeType.INTERNAL_DEBUG }.forEach { edge ->
            diagnostics += error("Internal/debug edge ${edge.label} is not allowed in semantic export.")
        }

        return diagnostics
    }

    private fun validateSemanticFull(
        graph: SemanticGraph,
        nodes: Map<String, SemanticNode>,
    ): List<SemanticDiagnostic> {
        val diagnostics = mutableListOf<SemanticDiagnostic>()
        val propositions = graph.nodes.filter { node -> node.type == SemanticNodeType.PROPOSITION }
        val predicates = graph.nodes.filter { node -> node.type == SemanticNodeType.PREDICATE }
        if (predicates.isNotEmpty() && propositions.isEmpty()) {
            diagnostics += error("Full semantic network must contain proposition point nodes.")
        }

        propositions.forEach { proposition ->
            val predEdges = graph.edges.filter { edge ->
                edge.source == proposition.id && edge.type == SemanticEdgeType.PRED
            }
            if (predEdges.isEmpty()) {
                diagnostics += error("Proposition ${proposition.id} has no PRED edge.")
            }
        }

        graph.edges.filter { edge -> edge.type == SemanticEdgeType.PRED }.forEach { edge ->
            if (nodes[edge.source]?.type != SemanticNodeType.PROPOSITION || nodes[edge.target]?.type != SemanticNodeType.PREDICATE) {
                diagnostics += error("PRED edge must go from proposition to predicate.")
            }
        }

        graph.edges.filter { edge -> edge.type == SemanticEdgeType.ARGUMENT }.forEach { edge ->
            if (nodes[edge.source]?.type != SemanticNodeType.PROPOSITION) {
                diagnostics += error("Full semantic argument ${edge.label} must start at proposition.")
            }
        }

        graph.edges.filter { edge -> edge.type in setOf(SemanticEdgeType.CHARACTERISTIC_ROLE, SemanticEdgeType.VALUE_ROLE) }
            .forEach { edge -> diagnostics += error("Frame role ${edge.label} is not allowed in full semantic network.") }

        return diagnostics
    }

    private fun validateSemanticShort(
        graph: SemanticGraph,
        nodes: Map<String, SemanticNode>,
    ): List<SemanticDiagnostic> {
        val diagnostics = mutableListOf<SemanticDiagnostic>()

        graph.nodes.filter { node -> node.type == SemanticNodeType.PROPOSITION }.forEach {
            diagnostics += error("Short semantic network must not contain proposition nodes.")
        }
        graph.edges.filter { edge -> edge.type == SemanticEdgeType.PRED }.forEach {
            diagnostics += error("Short semantic network must not contain PRED edges.")
        }
        graph.edges.filter { edge -> edge.type == SemanticEdgeType.ARGUMENT }.forEach { edge ->
            if (nodes[edge.source]?.type != SemanticNodeType.PREDICATE) {
                diagnostics += error("Short semantic argument ${edge.label} must start at predicate.")
            }
        }

        return diagnostics
    }

    private fun validateFrameModel(
        graph: SemanticGraph,
        nodes: Map<String, SemanticNode>,
    ): List<SemanticDiagnostic> {
        val diagnostics = mutableListOf<SemanticDiagnostic>()

        graph.nodes.filter { node -> node.type == SemanticNodeType.PROPOSITION }.forEach {
            diagnostics += error("Frame model must not contain proposition nodes.")
        }
        graph.edges.filter { edge -> edge.type == SemanticEdgeType.PRED }.forEach {
            diagnostics += error("Frame model must not contain PRED edges.")
        }

        graph.nodes.filter { node -> node.type == SemanticNodeType.CHARACTERISTIC_FRAME }.forEach { frame ->
            val labels = graph.edges.filter { edge -> edge.source == frame.id }.map { edge -> edge.label.lowercase() }.toSet()
            if (!labels.containsAll(setOf("ch", "v"))) {
                diagnostics += error("Characteristic frame ${frame.label} must contain ch and v roles.")
            }
        }

        graph.nodes.filter { node -> node.type == SemanticNodeType.EVENT_FRAME }.forEach { frame ->
            val labels = graph.edges.filter { edge -> edge.source == frame.id }.map { edge -> edge.label.lowercase() }.toSet()
            val declaredRoles = frame.roles
            val missing = declaredRoles.filterNot { role -> role.lowercase() in labels }
            if (declaredRoles.isEmpty()) {
                diagnostics += error("Event frame ${frame.label} must declare at least one role.")
            } else if (missing.isNotEmpty()) {
                diagnostics += error("Event frame ${frame.label} is missing declared role edges: ${missing.joinToString()}.")
            }
        }

        graph.edges.filter { edge -> edge.type in roleEdgeTypes }.forEach { edge ->
            val source = nodes[edge.source]
            if (source?.type !in frameNodeTypes) {
                diagnostics += error("Frame role ${edge.label} must start at a frame node.")
            }
        }

        return diagnostics
    }

    private fun error(message: String): SemanticDiagnostic =
        SemanticDiagnostic(SemanticDiagnosticSeverity.ERROR, message)

    companion object {
        private val roleEdgeTypes = setOf(
            SemanticEdgeType.ARGUMENT,
            SemanticEdgeType.CHARACTERISTIC_ROLE,
            SemanticEdgeType.VALUE_ROLE,
            SemanticEdgeType.FRAME_ROLE,
        )

        private val frameNodeTypes = setOf(
            SemanticNodeType.CHARACTERISTIC_FRAME,
            SemanticNodeType.EVENT_FRAME,
            SemanticNodeType.FUNCTIONAL_FRAME,
            SemanticNodeType.FRAME_INSTANCE,
        )
    }
}
