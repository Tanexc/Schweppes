package ru.mephi.schweppes.tool.sneps.graphviz.semantic

import ru.mephi.schweppes.tool.sneps.graphviz.GraphvizExportMode
import kotlin.test.Test
import kotlin.test.assertTrue

class SemanticGraphValidatorTest {
    @Test
    fun findsRoleToConceptError() {
        val graph = SemanticGraph(
            mode = GraphvizExportMode.SEMANTIC_SHORT,
            nodes = listOf(predicate("p", "Pays"), concept("user", "User")),
            edges = listOf(argument("p", "user", "a1")),
        )

        val diagnostics = SemanticGraphValidator().validate(graph)

        assertTrue(diagnostics.any { it.message.contains("must point to a variable") })
    }

    @Test
    fun findsIsaBetweenNonConcepts() {
        val graph = SemanticGraph(
            mode = GraphvizExportMode.SEMANTIC_SHORT,
            nodes = listOf(variable("x"), concept("user", "User")),
            edges = listOf(edge("variable:x", "user", SemanticEdgeType.ISA, "ISA")),
        )

        val diagnostics = SemanticGraphValidator().validate(graph)

        assertTrue(diagnostics.any { it.message.contains("ISA must connect concepts") })
    }

    @Test
    fun findsVariableWithoutTyping() {
        val graph = SemanticGraph(
            mode = GraphvizExportMode.SEMANTIC_SHORT,
            nodes = listOf(predicate("p", "Pays"), variable("x")),
            edges = listOf(argument("p", "variable:x", "a1")),
        )

        val diagnostics = SemanticGraphValidator().validate(graph)

        assertTrue(diagnostics.any { it.message.contains("has no typing edge") })
    }

    @Test
    fun acceptsCorrectFullSemanticGraph() {
        val graph = SemanticGraph(
            mode = GraphvizExportMode.SEMANTIC_FULL,
            nodes = listOf(
                proposition("m1"),
                predicate("p", "Pays"),
                variable("x"),
                concept("user", "User"),
            ),
            edges = listOf(
                edge("proposition:m1", "p", SemanticEdgeType.PRED, "PRED"),
                argument("proposition:m1", "variable:x", "a1"),
                edge("variable:x", "user", SemanticEdgeType.TYPING, "i"),
            ),
        )

        assertTrue(SemanticGraphValidator().validate(graph).isEmpty())
    }

    @Test
    fun acceptsCorrectShortSemanticGraph() {
        val graph = SemanticGraph(
            mode = GraphvizExportMode.SEMANTIC_SHORT,
            nodes = listOf(predicate("p", "Pays"), variable("x"), concept("user", "User")),
            edges = listOf(
                argument("p", "variable:x", "a1"),
                edge("variable:x", "user", SemanticEdgeType.TYPING, "i"),
            ),
        )

        assertTrue(SemanticGraphValidator().validate(graph).isEmpty())
    }

    @Test
    fun acceptsRoleToConstantWithoutVariableTyping() {
        val graph = SemanticGraph(
            mode = GraphvizExportMode.SEMANTIC_SHORT,
            nodes = listOf(predicate("p", "TeachesCourse"), constant("petrov", "Petrov")),
            edges = listOf(argument("p", "constant:petrov", "a1")),
        )

        assertTrue(SemanticGraphValidator().validate(graph).isEmpty())
    }

    @Test
    fun acceptsCorrectFrameGraph() {
        val graph = SemanticGraph(
            mode = GraphvizExportMode.FRAME_MODEL,
            nodes = listOf(
                frame("f", "Payment", SemanticNodeType.EVENT_FRAME, listOf("a1", "a2")),
                variable("x"),
                variable("y"),
                concept("user", "User"),
                concept("subscription", "Subscription"),
            ),
            edges = listOf(
                frameRole("f", "variable:x", "a1"),
                frameRole("f", "variable:y", "a2"),
                edge("variable:x", "user", SemanticEdgeType.TYPING, "i"),
                edge("variable:y", "subscription", SemanticEdgeType.TYPING, "i"),
            ),
        )

        assertTrue(SemanticGraphValidator().validate(graph).isEmpty())
    }

    private fun proposition(id: String): SemanticNode =
        SemanticNode("proposition:$id", "", SemanticNodeType.PROPOSITION)

    private fun predicate(id: String, label: String): SemanticNode =
        SemanticNode(id, label, SemanticNodeType.PREDICATE)

    private fun variable(label: String): SemanticNode =
        SemanticNode("variable:$label", label, SemanticNodeType.VARIABLE)

    private fun concept(id: String, label: String): SemanticNode =
        SemanticNode(id, label, SemanticNodeType.CONCEPT)

    private fun constant(id: String, label: String): SemanticNode =
        SemanticNode("constant:$id", label, SemanticNodeType.CONSTANT)

    private fun frame(
        id: String,
        label: String,
        type: SemanticNodeType,
        roles: List<String>,
    ): SemanticNode =
        SemanticNode(id, label, type, roles)

    private fun argument(source: String, target: String, label: String): SemanticEdge =
        edge(source, target, SemanticEdgeType.ARGUMENT, label)

    private fun frameRole(source: String, target: String, label: String): SemanticEdge =
        edge(source, target, SemanticEdgeType.FRAME_ROLE, label)

    private fun edge(source: String, target: String, type: SemanticEdgeType, label: String): SemanticEdge =
        SemanticEdge(source, target, type, label)
}
