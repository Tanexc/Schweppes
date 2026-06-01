package ru.mephi.schweppes.tool.sneps

import ru.mephi.schweppes.tool.sneps.domain.SnepsDotExportResult
import ru.mephi.schweppes.tool.sneps.graphviz.GraphvizExportMode
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

class SemanticShortGraphvizExportTest {
    @Test
    fun exportsShortSemanticNetworkWithoutPropositionsOrPredEdges() {
        val export = DefaultSnepsTool().exportDot(
            script = """
                (define pred a1 a2 sub-concept super-concept)
                (assert pred Pays a1 User a2 Subscription)
                (assert sub-concept Subscriber super-concept User)
            """.trimIndent(),
            mode = GraphvizExportMode.SEMANTIC_SHORT,
        )

        val dot = assertIs<SnepsDotExportResult.Success>(export).dot

        assertFalse(dot.contains("shape=\"point\""))
        assertFalse(dot.contains("label=\"PRED\""))
        assertFalse(dot.contains("label=\"pred\""))
        assertTrue(dot.contains("shape=\"rectangle\""))
        assertTrue(dot.contains("style=\"rounded,filled\""))
        assertTrue(dot.contains("\"predicate:pays\" -> \"variable:x\""))
        assertTrue(dot.contains("\"predicate:pays\" -> \"variable:y\""))
        assertTrue(dot.contains("label=\"a1\""))
        assertTrue(dot.contains("label=\"a2\""))
        assertTrue(dot.contains("shape=\"circle\""))
        assertTrue(dot.contains("style=\"dashed\""))
        assertTrue(dot.contains("label=\"i\""))
        assertTrue(dot.contains("label=\"ISA\""))
        assertFalse(dot.contains("\"predicate:pays\" -> \"concept:user\" [label=\"a1\""))
        assertFalse(dot.contains("\"predicate:pays\" -> \"concept:subscription\" [label=\"a2\""))
    }

    @Test
    fun exportsLmsShortSemanticReportWithoutPropositionsOrInternalLabels() {
        val export = DefaultSnepsTool().exportDot(
            script = LmsSnepsScript,
            mode = GraphvizExportMode.SEMANTIC_SHORT,
        )

        val result = assertIs<SnepsDotExportResult.Success>(export)
        val dot = result.dot

        assertFalse(dot.contains("shape=\"point\""))
        assertFalse(dot.contains("label=\"PRED\""))
        assertFalse(dot.contains("label=\"pred\""))
        assertFalse(dot.contains("\"P0\""))
        assertFalse(dot.contains("\"P1\""))
        assertTrue(dot.contains("label=\"TeachesCourse\""))
        assertTrue(dot.contains("\"predicate:teachescourse:r1\" -> \"constant:petrov\""))
        assertTrue(dot.contains("\"predicate:enrolledincourse:r2\" -> \"constant:anna\""))
        assertTrue(dot.contains("\"predicate:enrolledincourse:r3\" -> \"constant:gregory\""))
        assertFalse(dot.contains("\"predicate:enrolledincourse\" -> \"constant:anna\""))
        assertTrue(dot.contains("label=\"EnrolledInCourse\""))
        assertTrue(dot.contains("label=\"CourseHasLecture\""))
        assertTrue(dot.contains("label=\"SubmissionForAssignment\""))
        assertTrue(dot.contains("rankdir=\"TB\""))
        assertTrue(dot.contains("label=\"a1\""))
        assertTrue(dot.contains("label=\"a2\""))
        assertTrue(dot.contains("label=\"a3\""))
        assertFalse(Regex("""label="M\d+!?"""").containsMatchIn(dot))
        assertNoServiceLabels(dot)
        assertFalse(result.diagnostics.any { it.contains("Role a1 pointed to") })
    }
}
