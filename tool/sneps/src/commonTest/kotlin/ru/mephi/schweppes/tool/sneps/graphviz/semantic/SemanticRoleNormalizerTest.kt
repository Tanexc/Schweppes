package ru.mephi.schweppes.tool.sneps.graphviz.semantic

import ru.mephi.schweppes.tool.sneps.graphviz.GraphvizExportMode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SemanticRoleNormalizerTest {
    @Test
    fun convertsRoleToConceptIntoRoleToVariableAndVariableTyping() {
        val graph = SemanticGraph(
            mode = GraphvizExportMode.SEMANTIC_SHORT,
            nodes = listOf(
                predicate("p", "Pays"),
                concept("user", "User"),
                concept("subscription", "Subscription"),
            ),
            edges = listOf(
                argument("p", "user", "a1", "User"),
                argument("p", "subscription", "a2", "Subscription"),
            ),
        )

        val normalized = SemanticRoleNormalizer().normalize(graph)

        assertTrue(normalized.edges.any { it.source == "p" && it.target == "variable:x" && it.label == "a1" })
        assertTrue(normalized.edges.any { it.source == "p" && it.target == "variable:y" && it.label == "a2" })
        assertTrue(normalized.edges.any { it.source == "variable:x" && it.target == "user" && it.label == "i" })
        assertTrue(normalized.edges.any { it.source == "variable:y" && it.target == "subscription" && it.label == "i" })
        assertFalse(normalized.diagnostics.any { it.message.contains("added variable") })
    }

    @Test
    fun reusesStableVariableForSharedParticipant() {
        val graph = SemanticGraph(
            mode = GraphvizExportMode.SEMANTIC_SHORT,
            nodes = listOf(
                predicate("p1", "Enrolls"),
                predicate("p2", "Pays"),
                concept("user", "User"),
            ),
            edges = listOf(
                argument("p1", "user", "a1", "User"),
                argument("p2", "user", "a1", "User"),
            ),
        )

        val normalized = SemanticRoleNormalizer().normalize(graph)
        val roleTargets = normalized.edges
            .filter { it.type == SemanticEdgeType.ARGUMENT }
            .map(SemanticEdge::target)
            .toSet()

        assertEquals(setOf("variable:x"), roleTargets)
        assertEquals(1, normalized.nodes.count { it.type == SemanticNodeType.VARIABLE })
    }

    @Test
    fun leavesRoleToConstantUntouched() {
        val graph = SemanticGraph(
            mode = GraphvizExportMode.SEMANTIC_SHORT,
            nodes = listOf(
                predicate("p", "TeachesCourse"),
                constant("petrov", "Petrov"),
            ),
            edges = listOf(
                argument("p", "petrov", "a1", "Petrov"),
            ),
        )

        val normalized = SemanticRoleNormalizer().normalize(graph)

        assertTrue(normalized.edges.any { it.source == "p" && it.target == "petrov" && it.label == "a1" })
        assertEquals(0, normalized.nodes.count { it.type == SemanticNodeType.VARIABLE })
        assertFalse(normalized.diagnostics.any { it.message.contains("added variable") })
    }

    private fun predicate(id: String, label: String): SemanticNode =
        SemanticNode(id, label, SemanticNodeType.PREDICATE)

    private fun concept(id: String, label: String): SemanticNode =
        SemanticNode(id, label, SemanticNodeType.CONCEPT)

    private fun constant(id: String, label: String): SemanticNode =
        SemanticNode(id, label, SemanticNodeType.CONSTANT)

    private fun argument(source: String, target: String, label: String, targetKey: String): SemanticEdge =
        SemanticEdge(
            source = source,
            target = target,
            type = SemanticEdgeType.ARGUMENT,
            label = label,
            originalTargetKey = targetKey,
        )
}
