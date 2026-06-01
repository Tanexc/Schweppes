package ru.mephi.schweppes.tool.sneps.graphviz.educational

import ru.mephi.schweppes.tool.sneps.graphviz.GraphvizExportMode

internal class EducationalGraphValidator {
    fun validate(graph: EducationalGraph): List<EducationalDiagnostic> {
        val diagnostics = mutableListOf<EducationalDiagnostic>()
        val nodes = graph.nodes.associateBy(EducationalNode::id)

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
        graph: EducationalGraph,
        nodes: Map<String, EducationalNode>,
    ): List<EducationalDiagnostic> {
        val diagnostics = mutableListOf<EducationalDiagnostic>()

        graph.edges.filter { edge -> edge.type in roleEdgeTypes }.forEach { edge ->
            val target = nodes[edge.target]
            if (target == null) {
                diagnostics += error("Role ${edge.label} points to missing node ${edge.target}.")
            } else if (target.type == EducationalNodeType.CONCEPT) {
                diagnostics += error("Role ${edge.label} must point to a variable or constant, not to concept ${target.label}.")
            }
        }

        graph.edges.filter { edge -> edge.type == EducationalEdgeType.ISA }.forEach { edge ->
            val source = nodes[edge.source]
            val target = nodes[edge.target]
            if (source?.type != EducationalNodeType.CONCEPT || target?.type != EducationalNodeType.CONCEPT) {
                diagnostics += error("ISA must connect concepts only: ${source?.label.orEmpty()} -> ${target?.label.orEmpty()}.")
            }
        }

        graph.nodes.filter { node -> node.type == EducationalNodeType.VARIABLE }.forEach { variable ->
            val hasTyping = graph.edges.any { edge ->
                edge.source == variable.id &&
                    edge.type == EducationalEdgeType.TYPING &&
                    edge.label.equals("i", ignoreCase = true) &&
                    nodes[edge.target]?.type == EducationalNodeType.CONCEPT
            }
            if (!hasTyping) {
                diagnostics += error("Variable ${variable.label} has no typing edge i to a concept.")
            }
        }

        graph.edges.filter { edge -> edge.type == EducationalEdgeType.INTERNAL_DEBUG }.forEach { edge ->
            diagnostics += error("Internal/debug edge ${edge.label} is not allowed in educational export.")
        }

        return diagnostics
    }

    private fun validateSemanticFull(
        graph: EducationalGraph,
        nodes: Map<String, EducationalNode>,
    ): List<EducationalDiagnostic> {
        val diagnostics = mutableListOf<EducationalDiagnostic>()
        val propositions = graph.nodes.filter { node -> node.type == EducationalNodeType.PROPOSITION }
        val predicates = graph.nodes.filter { node -> node.type == EducationalNodeType.PREDICATE }
        if (predicates.isNotEmpty() && propositions.isEmpty()) {
            diagnostics += error("Full semantic network must contain proposition point nodes.")
        }

        propositions.forEach { proposition ->
            val predEdges = graph.edges.filter { edge ->
                edge.source == proposition.id && edge.type == EducationalEdgeType.PRED
            }
            if (predEdges.isEmpty()) {
                diagnostics += error("Proposition ${proposition.id} has no PRED edge.")
            }
        }

        graph.edges.filter { edge -> edge.type == EducationalEdgeType.PRED }.forEach { edge ->
            if (nodes[edge.source]?.type != EducationalNodeType.PROPOSITION || nodes[edge.target]?.type != EducationalNodeType.PREDICATE) {
                diagnostics += error("PRED edge must go from proposition to predicate.")
            }
        }

        graph.edges.filter { edge -> edge.type == EducationalEdgeType.ARGUMENT }.forEach { edge ->
            if (nodes[edge.source]?.type != EducationalNodeType.PROPOSITION) {
                diagnostics += error("Full semantic argument ${edge.label} must start at proposition.")
            }
        }

        graph.edges.filter { edge -> edge.type in setOf(EducationalEdgeType.CHARACTERISTIC_ROLE, EducationalEdgeType.VALUE_ROLE) }
            .forEach { edge -> diagnostics += error("Frame role ${edge.label} is not allowed in full semantic network.") }

        return diagnostics
    }

    private fun validateSemanticShort(
        graph: EducationalGraph,
        nodes: Map<String, EducationalNode>,
    ): List<EducationalDiagnostic> {
        val diagnostics = mutableListOf<EducationalDiagnostic>()

        graph.nodes.filter { node -> node.type == EducationalNodeType.PROPOSITION }.forEach {
            diagnostics += error("Short semantic network must not contain proposition nodes.")
        }
        graph.edges.filter { edge -> edge.type == EducationalEdgeType.PRED }.forEach {
            diagnostics += error("Short semantic network must not contain PRED edges.")
        }
        graph.edges.filter { edge -> edge.type == EducationalEdgeType.ARGUMENT }.forEach { edge ->
            if (nodes[edge.source]?.type != EducationalNodeType.PREDICATE) {
                diagnostics += error("Short semantic argument ${edge.label} must start at predicate.")
            }
        }

        return diagnostics
    }

    private fun validateFrameModel(
        graph: EducationalGraph,
        nodes: Map<String, EducationalNode>,
    ): List<EducationalDiagnostic> {
        val diagnostics = mutableListOf<EducationalDiagnostic>()

        graph.nodes.filter { node -> node.type == EducationalNodeType.PROPOSITION }.forEach {
            diagnostics += error("Frame model must not contain proposition nodes.")
        }
        graph.edges.filter { edge -> edge.type == EducationalEdgeType.PRED }.forEach {
            diagnostics += error("Frame model must not contain PRED edges.")
        }

        graph.nodes.filter { node -> node.type == EducationalNodeType.CHARACTERISTIC_FRAME }.forEach { frame ->
            val labels = graph.edges.filter { edge -> edge.source == frame.id }.map { edge -> edge.label.lowercase() }.toSet()
            if (!labels.containsAll(setOf("ch", "v"))) {
                diagnostics += error("Characteristic frame ${frame.label} must contain ch and v roles.")
            }
        }

        graph.nodes.filter { node -> node.type == EducationalNodeType.EVENT_FRAME }.forEach { frame ->
            val labels = graph.edges.filter { edge -> edge.source == frame.id }.map { edge -> edge.label.lowercase() }.toSet()
            val declaredRoles = frame.roles.filter { role -> role.lowercase().matches(Regex("a\\d+")) }
            val missing = declaredRoles.filterNot { role -> role.lowercase() in labels }
            if (declaredRoles.isEmpty() || missing.isNotEmpty()) {
                diagnostics += error("Event frame ${frame.label} must contain declared a1/a2/a3/a4 role edges.")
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

    private fun error(message: String): EducationalDiagnostic =
        EducationalDiagnostic(EducationalDiagnosticSeverity.ERROR, message)

    companion object {
        private val roleEdgeTypes = setOf(
            EducationalEdgeType.ARGUMENT,
            EducationalEdgeType.CHARACTERISTIC_ROLE,
            EducationalEdgeType.VALUE_ROLE,
            EducationalEdgeType.FRAME_ROLE,
        )

        private val frameNodeTypes = setOf(
            EducationalNodeType.CHARACTERISTIC_FRAME,
            EducationalNodeType.EVENT_FRAME,
            EducationalNodeType.FUNCTIONAL_FRAME,
            EducationalNodeType.FRAME_INSTANCE,
        )
    }
}
