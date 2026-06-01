package ru.mephi.schweppes.tool.sneps.graphviz.educational

import ru.mephi.schweppes.tool.sneps.graphviz.GraphvizExportMode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class EducationalRoleNormalizerTest {
    @Test
    fun convertsRoleToConceptIntoRoleToVariableAndVariableTyping() {
        val graph = EducationalGraph(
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

        val normalized = EducationalRoleNormalizer().normalize(graph)

        assertTrue(normalized.edges.any { it.source == "p" && it.target == "variable:x" && it.label == "a1" })
        assertTrue(normalized.edges.any { it.source == "p" && it.target == "variable:y" && it.label == "a2" })
        assertTrue(normalized.edges.any { it.source == "variable:x" && it.target == "user" && it.label == "i" })
        assertTrue(normalized.edges.any { it.source == "variable:y" && it.target == "subscription" && it.label == "i" })
        assertFalse(normalized.diagnostics.any { it.message.contains("added variable") })
    }

    @Test
    fun reusesStableVariableForSharedParticipant() {
        val graph = EducationalGraph(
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

        val normalized = EducationalRoleNormalizer().normalize(graph)
        val roleTargets = normalized.edges
            .filter { it.type == EducationalEdgeType.ARGUMENT }
            .map(EducationalEdge::target)
            .toSet()

        assertEquals(setOf("variable:x"), roleTargets)
        assertEquals(1, normalized.nodes.count { it.type == EducationalNodeType.VARIABLE })
    }

    @Test
    fun leavesRoleToConstantUntouched() {
        val graph = EducationalGraph(
            mode = GraphvizExportMode.SEMANTIC_SHORT,
            nodes = listOf(
                predicate("p", "TeachesCourse"),
                constant("petrov", "Petrov"),
            ),
            edges = listOf(
                argument("p", "petrov", "a1", "Petrov"),
            ),
        )

        val normalized = EducationalRoleNormalizer().normalize(graph)

        assertTrue(normalized.edges.any { it.source == "p" && it.target == "petrov" && it.label == "a1" })
        assertEquals(0, normalized.nodes.count { it.type == EducationalNodeType.VARIABLE })
        assertFalse(normalized.diagnostics.any { it.message.contains("added variable") })
    }

    private fun predicate(id: String, label: String): EducationalNode =
        EducationalNode(id, label, EducationalNodeType.PREDICATE)

    private fun concept(id: String, label: String): EducationalNode =
        EducationalNode(id, label, EducationalNodeType.CONCEPT)

    private fun constant(id: String, label: String): EducationalNode =
        EducationalNode(id, label, EducationalNodeType.CONSTANT)

    private fun argument(source: String, target: String, label: String, targetKey: String): EducationalEdge =
        EducationalEdge(
            source = source,
            target = target,
            type = EducationalEdgeType.ARGUMENT,
            label = label,
            originalTargetKey = targetKey,
        )
}
