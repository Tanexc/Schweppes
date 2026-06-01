package ru.mephi.schweppes.tool.sneps

import ru.mephi.schweppes.tool.sneps.domain.SnepsDotExportResult
import ru.mephi.schweppes.tool.sneps.graphviz.GraphvizExportMode
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

class SemanticFullGraphvizExportTest {
    @Test
    fun exportsFullSemanticNetworkWithPropositionsPredicatesVariablesTypingAndIsa() {
        val export = DefaultSnepsTool().exportDot(
            script = """
                (define pred a1 a2 sub-concept super-concept)
                (assert pred Enrolls a1 User a2 Course)
                (assert sub-concept Student super-concept User)
            """.trimIndent(),
            mode = GraphvizExportMode.SEMANTIC_FULL,
        )

        val dot = assertIs<SnepsDotExportResult.Success>(export).dot

        assertFalse(dot.contains("shape=\"point\""))
        assertTrue(dot.contains("\"P0\""))
        assertTrue(dot.contains("label=\"∧\""))
        assertTrue(dot.contains("\"P1\""))
        assertTrue(dot.contains("label=\"P1\""))
        assertTrue(dot.contains("label=\"pred\""))
        assertTrue(dot.contains("label=\"a1\""))
        assertTrue(dot.contains("label=\"a2\""))
        assertTrue(dot.contains("shape=\"circle\""))
        assertTrue(dot.contains("style=\"dashed\""))
        assertTrue(dot.contains("label=\"i\""))
        assertTrue(dot.contains("label=\"ISA\""))
        assertTrue(dot.contains("\"P1\" -> \"variable:x\""))
        assertTrue(dot.contains("\"P1\" -> \"variable:y\""))
        assertFalse(dot.contains("\"P1\" -> \"concept:user\" [label=\"a1\""))
        assertFalse(dot.contains("\"P1\" -> \"concept:course\" [label=\"a2\""))
    }

    @Test
    fun exportsLmsFullSemanticReportWithoutInternalSnepsWires() {
        val export = DefaultSnepsTool().exportDot(
            script = LmsSnepsScript,
            mode = GraphvizExportMode.SEMANTIC_FULL,
        )

        val result = assertIs<SnepsDotExportResult.Success>(export)
        val dot = result.dot

        assertFalse(dot.contains("shape=\"point\""))
        assertTrue(dot.contains("\"P0\""))
        assertTrue(dot.contains("label=\"∧\""))
        assertTrue(dot.contains("\"P1\""))
        assertTrue(dot.contains("label=\"P1\""))
        assertTrue(dot.contains("\"P10\""))
        assertTrue(dot.contains("label=\"P10\""))
        assertTrue(dot.contains("label=\"pred\""))
        assertFalse(dot.contains("label=\"PRED\""))
        assertTrue(dot.contains("label=\"TeachesCourse\""))
        assertTrue(dot.contains("\"P1\" -> \"predicate:teachescourse\""))
        assertTrue(dot.contains("\"P1\" -> \"constant:petrov\""))
        assertTrue(dot.contains("\"P1\" -> \"constant:kotlinbackend\""))
        assertTrue(dot.contains("\"P0\" -> \"P1\""))
        assertTrue(dot.contains("\"P0\" -> \"P10\""))
        assertTrue(dot.contains("label=\"a1\""))
        assertTrue(dot.contains("label=\"a2\""))
        assertTrue(dot.contains("label=\"a3\""))
        assertTrue(dot.contains("label=\"ISA\""))
        assertTrue(dot.contains("\"constant:petrov\""))
        assertTrue(dot.contains("\"constant:kotlinbackend\""))
        assertFalse(dot.contains("\"constant:anna\" -> \"concept:user\""))
        assertNoServiceLabels(dot)
        assertFalse(result.diagnostics.any { it.contains("Role a1 pointed to") })
    }
}
