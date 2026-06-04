package ru.mephi.schweppes.tool.sneps

import ru.mephi.schweppes.tool.sneps.core.SnepsScriptRunner
import ru.mephi.schweppes.tool.sneps.graphviz.GraphvizExportMode
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class DomainAgnosticGraphvizExportTest {
    @Test
    fun doesNotApplySpecialLayoutToLmsEntityNames() {
        val dot = export(
            """
            (define instance concept)
            (assert instance Anna concept Student)
            (assert instance Petrov concept Teacher)
            """
        )

        assertTrue(dot.contains("label=\"i\""))
        assertFalse(dot.contains("""{ rank=same; "constant:petrov"; "constant:anna"; }"""))
        assertFalse(dot.contains("""{ rank=same; "concept:student"; "concept:teacher"; }"""))
    }

    @Test
    fun relationRolesFollowInputInsteadOfDomainMapping() {
        val dot = export(
            """
            (define rel-instance rel-type course teacher)
            (assert rel-instance R1 rel-type TeachesCourse course Kotlin teacher Petrov)
            """
        )

        assertTrue(dot.contains(""""predicate:teachescourse:r1" -> "constant:kotlin" [label="course""""))
        assertTrue(dot.contains(""""predicate:teachescourse:r1" -> "constant:petrov" [label="teacher""""))
    }

    @Test
    fun genericRelationKeepsArgumentRoleNames() {
        val dot = export(
            """
            (define relation arg1 arg2)
            (assert relation Borrows arg1 Reader1 arg2 Book1)
            """
        )

        assertTrue(dot.contains(""""predicate:borrows" -> "constant:reader1" [label="arg1""""))
        assertTrue(dot.contains(""""predicate:borrows" -> "constant:book1" [label="arg2""""))
    }

    @Test
    fun rendersIsaWithEmptyArrowhead() {
        val dot = export(
            """
            (define sub-concept super-concept)
            (assert sub-concept Student super-concept Person)
            """
        )

        assertTrue(dot.contains("""label="ISA""""))
        assertTrue(dot.contains("""arrowhead="empty""""))
    }

    private fun export(script: String): String {
        val runner = SnepsScriptRunner()
        runner.run(script.trimIndent())
        return runner.graphExport(GraphvizExportMode.SEMANTIC_SHORT).dot
    }
}
