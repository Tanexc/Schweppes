package ru.mephi.schweppes.tool.sneps.graphviz.educational

import ru.mephi.schweppes.tool.sneps.graphviz.GraphvizExportMode
import kotlin.test.Test
import kotlin.test.assertTrue

class EducationalGraphValidatorTest {
    @Test
    fun findsRoleToConceptError() {
        val graph = EducationalGraph(
            mode = GraphvizExportMode.SEMANTIC_SHORT,
            nodes = listOf(predicate("p", "Pays"), concept("user", "User")),
            edges = listOf(argument("p", "user", "a1")),
        )

        val diagnostics = EducationalGraphValidator().validate(graph)

        assertTrue(diagnostics.any { it.message.contains("must point to a variable") })
    }

    @Test
    fun findsIsaBetweenNonConcepts() {
        val graph = EducationalGraph(
            mode = GraphvizExportMode.SEMANTIC_SHORT,
            nodes = listOf(variable("x"), concept("user", "User")),
            edges = listOf(edge("variable:x", "user", EducationalEdgeType.ISA, "ISA")),
        )

        val diagnostics = EducationalGraphValidator().validate(graph)

        assertTrue(diagnostics.any { it.message.contains("ISA must connect concepts") })
    }

    @Test
    fun findsVariableWithoutTyping() {
        val graph = EducationalGraph(
            mode = GraphvizExportMode.SEMANTIC_SHORT,
            nodes = listOf(predicate("p", "Pays"), variable("x")),
            edges = listOf(argument("p", "variable:x", "a1")),
        )

        val diagnostics = EducationalGraphValidator().validate(graph)

        assertTrue(diagnostics.any { it.message.contains("has no typing edge") })
    }

    @Test
    fun acceptsCorrectFullSemanticGraph() {
        val graph = EducationalGraph(
            mode = GraphvizExportMode.SEMANTIC_FULL,
            nodes = listOf(
                proposition("m1"),
                predicate("p", "Pays"),
                variable("x"),
                concept("user", "User"),
            ),
            edges = listOf(
                edge("proposition:m1", "p", EducationalEdgeType.PRED, "PRED"),
                argument("proposition:m1", "variable:x", "a1"),
                edge("variable:x", "user", EducationalEdgeType.TYPING, "i"),
            ),
        )

        assertTrue(EducationalGraphValidator().validate(graph).isEmpty())
    }

    @Test
    fun acceptsCorrectShortSemanticGraph() {
        val graph = EducationalGraph(
            mode = GraphvizExportMode.SEMANTIC_SHORT,
            nodes = listOf(predicate("p", "Pays"), variable("x"), concept("user", "User")),
            edges = listOf(
                argument("p", "variable:x", "a1"),
                edge("variable:x", "user", EducationalEdgeType.TYPING, "i"),
            ),
        )

        assertTrue(EducationalGraphValidator().validate(graph).isEmpty())
    }

    @Test
    fun acceptsRoleToConstantWithoutVariableTyping() {
        val graph = EducationalGraph(
            mode = GraphvizExportMode.SEMANTIC_SHORT,
            nodes = listOf(predicate("p", "TeachesCourse"), constant("petrov", "Petrov")),
            edges = listOf(argument("p", "constant:petrov", "a1")),
        )

        assertTrue(EducationalGraphValidator().validate(graph).isEmpty())
    }

    @Test
    fun acceptsCorrectFrameGraph() {
        val graph = EducationalGraph(
            mode = GraphvizExportMode.FRAME_MODEL,
            nodes = listOf(
                frame("f", "Payment", EducationalNodeType.EVENT_FRAME, listOf("a1", "a2")),
                variable("x"),
                variable("y"),
                concept("user", "User"),
                concept("subscription", "Subscription"),
            ),
            edges = listOf(
                frameRole("f", "variable:x", "a1"),
                frameRole("f", "variable:y", "a2"),
                edge("variable:x", "user", EducationalEdgeType.TYPING, "i"),
                edge("variable:y", "subscription", EducationalEdgeType.TYPING, "i"),
            ),
        )

        assertTrue(EducationalGraphValidator().validate(graph).isEmpty())
    }

    private fun proposition(id: String): EducationalNode =
        EducationalNode("proposition:$id", "", EducationalNodeType.PROPOSITION)

    private fun predicate(id: String, label: String): EducationalNode =
        EducationalNode(id, label, EducationalNodeType.PREDICATE)

    private fun variable(label: String): EducationalNode =
        EducationalNode("variable:$label", label, EducationalNodeType.VARIABLE)

    private fun concept(id: String, label: String): EducationalNode =
        EducationalNode(id, label, EducationalNodeType.CONCEPT)

    private fun constant(id: String, label: String): EducationalNode =
        EducationalNode("constant:$id", label, EducationalNodeType.CONSTANT)

    private fun frame(
        id: String,
        label: String,
        type: EducationalNodeType,
        roles: List<String>,
    ): EducationalNode =
        EducationalNode(id, label, type, roles)

    private fun argument(source: String, target: String, label: String): EducationalEdge =
        edge(source, target, EducationalEdgeType.ARGUMENT, label)

    private fun frameRole(source: String, target: String, label: String): EducationalEdge =
        edge(source, target, EducationalEdgeType.FRAME_ROLE, label)

    private fun edge(source: String, target: String, type: EducationalEdgeType, label: String): EducationalEdge =
        EducationalEdge(source, target, type, label)
}
