package ru.mephi.schweppes.tool.sneps

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import ru.mephi.schweppes.tool.sneps.application.service.LmsKnowledgeBaseFactory
import ru.mephi.schweppes.tool.sneps.application.service.SnepsEngine
import ru.mephi.schweppes.tool.sneps.application.service.SnepsScriptRunner
import ru.mephi.schweppes.tool.sneps.domain.model.Atom
import ru.mephi.schweppes.tool.sneps.domain.model.Term

class SnepsEngineTest {
    private val engine = LmsKnowledgeBaseFactory.create()

    @Test
    fun conceptInstanceFollowsTransitiveIsa() {
        assertTrue(engine.isInstanceOf("Анна", "Студент"))
        assertTrue(engine.isInstanceOf("Анна", "Пользователь"))
        assertTrue(engine.isInstanceOf("Анна", "Лицо"))
        assertFalse(engine.isInstanceOf("Анна", "Преподаватель"))
    }

    @Test
    fun conceptHasExplicitIntensional() {
        val student = engine.snapshot.concepts.first { it.name.value == "Студент" }

        assertTrue(student.intensional.definition.contains("пользователь"))
        assertTrue(student.intensional.essentialFeatures.any { it.contains("курс") })
    }

    @Test
    fun extensionIsComputedByInstanceAndIsa() {
        assertEquals(
            setOf("Анна", "Григорий"),
            engine.extensionOf("Студент").map { it.value }.toSet()
        )

        assertTrue(
            engine.extensionOf("Пользователь")
                .map { it.value }
                .containsAll(listOf("Анна", "Григорий", "Петров"))
        )
    }

    @Test
    fun frameInstanceFollowsFrameIsa() {
        assertTrue(engine.isFrameInstanceOf("r2", "ЗаписанНаКурс"))
        assertTrue(engine.isFrameInstanceOf("r2", "УчастиеВКурсе"))
        assertFalse(engine.isFrameInstanceOf("r2", "ВедетКурс"))
        assertFalse(engine.isFrameInstanceOf("r4", "УчастиеВКурсе"))
    }

    @Test
    fun ruleEngineDeducesIsaAndFrameIsa() {
        assertTrue(
            engine.deduce(
                Atom(
                    "ISA",
                    listOf(
                        Term.Constant("Студент"),
                        Term.Constant("Лицо")
                    )
                )
            ).isNotEmpty()
        )

        assertTrue(
            engine.deduce(
                Atom(
                    "frame-instance-of",
                    listOf(
                        Term.Constant("r1"),
                        Term.Constant("УчастиеВКурсе")
                    )
                )
            ).isNotEmpty()
        )
    }

    @Test
    fun graphExportIsNotEmpty() {
        val graph = engine.exportGraph()

        assertTrue(graph.nodes.isNotEmpty())
        assertTrue(graph.edges.isNotEmpty())
        assertTrue(graph.toDot().contains("digraph"))
    }

    @Test
    fun snepsulScriptRunnerSupportsCoreCommands() {
        val local = SnepsEngine()

        val result = SnepsScriptRunner(local).run(
            """
            (resetnet t)
            (define instance concept sub-concept super-concept)
            (assert sub-concept Student super-concept User)
            (assert sub-concept User super-concept Person)
            (assert instance Anna concept Student)
            """.trimIndent()
        )

        val errors = result.errors.joinToString(separator = "\n") { it.message }
        val outputs = result.outputs.joinToString(separator = "\n")

        assertTrue(result.errors.isEmpty(), errors)
        assertTrue(result.outputs.isNotEmpty(), "Expected non-empty SNePSUL output")
        assertTrue(
            outputs.contains("Knowledge base reset"),
            "Expected reset output, actual output:\n$outputs"
        )
        assertTrue(
            outputs.contains("Defined relations"),
            "Expected relation definition output, actual output:\n$outputs"
        )
        assertEquals(
            3,
            result.outputs.count { it.startsWith("Asserted M") },
            "Expected three asserted nodes, actual output:\n$outputs"
        )
    }

    @Test
    fun primitiveActionSayWorks() {
        val result = engine.perform(
            Atom(
                "say",
                listOf(
                    Term.Constant("Hello"),
                    Term.Constant("SNePS")
                )
            )
        )

        assertTrue(result.success)
        assertTrue(result.output.first().contains("Hello"))
    }
}