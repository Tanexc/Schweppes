package ru.mephi.schweppes.tool.sneps

import kotlin.test.Test
import kotlin.test.assertTrue
import kotlin.test.assertEquals
import ru.mephi.schweppes.tool.sneps.application.service.*
import ru.mephi.schweppes.tool.sneps.domain.model.*
import ru.mephi.schweppes.tool.sneps.domain.service.*

class SnepsCompatibilityV4Test {
    @Test
    fun fullSnepsUlParserParsesCoreCommands() {
        val commands = FullSnepsUlParser("""
            (resetnet t)
            (define member class)
            (assert member Socrates class Human)
            (deduce member Socrates class Human)
        """.trimIndent()).parseCommands()
        assertEquals(4, commands.size)
        assertTrue(commands[1] is SnepsUlCommand.DefineRelations)
        assertTrue(commands[2] is SnepsUlCommand.Assert)
    }

    @Test
    fun snepsLogCompatibilityExecutesAskWh() {
        val engine = SnepsEngine()
        engine.assertFact(Atom("Human", listOf(Term.Constant("Socrates"))))
        val output = SnepsLogCompatibilityService(engine).execute("askwh Human(?x)?")
        assertTrue(output.flatMap { it.output }.joinToString("\n").contains("Socrates"))
    }

    @Test
    fun snipAgendaReturnsReports() {
        val facts = setOf(Atom("Human", listOf(Term.Constant("Socrates"))))
        val engine = SnipAgendaChannelEngineV4(factsProvider = { facts }, rulesProvider = { emptyList() })
        val result = engine.backward(Atom("Human", listOf(Term.Variable("x"))))
        assertTrue(result.reports.isNotEmpty())
        assertTrue(result.trace.isNotEmpty())
    }

    @Test
    fun snebrDetectsContradiction() {
        val pos = Atom("P", listOf(Term.Constant("a")))
        val neg = pos.copy(positive = false)
        val support = listOf(
            SupportSet("s1", pos, setOf(NodeId("M1"))),
            SupportSet("s2", neg, setOf(NodeId("M2")))
        )
        val result = SnebrFullBeliefRevisionService().revise(NetworkContext(SnepsDefaults.DefaultContext), setOf(pos, neg), emptySet(), support)
        assertTrue(result.contradictions.isNotEmpty())
        assertTrue(result.decisions.isNotEmpty())
    }

    @Test
    fun uiFacadeBuildsInspector() {
        val engine = LmsKnowledgeBaseFactory.create()
        val ui = SnepsUiFacadeV4(engine)
        val graph = ui.canvasGraph()
        assertTrue(graph.nodes.isNotEmpty())
        val inspector = ui.inspectNode("Анна")
        assertEquals("Анна", inspector.id)
    }
}
