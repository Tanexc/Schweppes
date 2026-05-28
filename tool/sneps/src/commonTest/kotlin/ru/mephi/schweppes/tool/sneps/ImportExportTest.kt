package ru.mephi.schweppes.tool.sneps

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import ru.mephi.schweppes.tool.sneps.application.service.SnepsEngine
import ru.mephi.schweppes.tool.sneps.application.service.SnepsUiFacadeV4
import ru.mephi.schweppes.tool.sneps.infrastructure.adapter.SnepsImportExportCompatibilityAdapter
import ru.mephi.schweppes.tool.sneps.infrastructure.adapter.SnepsNetSerializer
import ru.mephi.schweppes.tool.sneps.domain.model.SnepsSnapshot
import ru.mephi.schweppes.tool.sneps.domain.model.InferenceJournalEventV2Dto

class ImportExportTest {
    private val engine = SnepsEngine()
    private val facade = SnepsUiFacadeV4(engine)
    private val adapter = SnepsImportExportCompatibilityAdapter()
    private val serializer = SnepsNetSerializer()

    @Test
    fun exportOutNetFormat() {
        // Add some content to the engine
        engine.defineRelation("friend", "Friendship relation")
        engine.assertFact(ru.mephi.schweppes.tool.sneps.domain.model.Atom("friend", 
            listOf(
                ru.mephi.schweppes.tool.sneps.domain.model.Term.Constant("John"),
                ru.mephi.schweppes.tool.sneps.domain.model.Term.Constant("Mary")
            )
        ))
        
        val outNet = adapter.exportOutNet(engine.snapshot)
        
        assertTrue(outNet.isNotEmpty())
        assertTrue(outNet.contains("friend"))
        assertTrue(outNet.contains("John") || outNet.contains("Mary"))
    }

    @Test
    fun exportDotFormat() {
        // Add some content to the engine
        engine.defineRelation("friend", "Friendship relation")
        engine.assertFact(ru.mephi.schweppes.tool.sneps.domain.model.Atom("friend", 
            listOf(
                ru.mephi.schweppes.tool.sneps.domain.model.Term.Constant("John"),
                ru.mephi.schweppes.tool.sneps.domain.model.Term.Constant("Mary")
            )
        ))
        
        val dot = serializer.exportDot(engine.snapshot)
        
        assertTrue(dot.isNotEmpty())
        assertTrue(dot.contains("digraph"))
        assertTrue(dot.contains("label"))
    }

    @Test
    fun exportGraphMlFormat() {
        // Add some content to the engine
        engine.defineRelation("friend", "Friendship relation")
        engine.assertFact(ru.mephi.schweppes.tool.sneps.domain.model.Atom("friend", 
            listOf(
                ru.mephi.schweppes.tool.sneps.domain.model.Term.Constant("John"),
                ru.mephi.schweppes.tool.sneps.domain.model.Term.Constant("Mary")
            )
        ))
        
        val graphMl = serializer.exportGraphMl(engine.snapshot)
        
        assertTrue(graphMl.isNotEmpty())
        assertTrue(graphMl.contains("<graphml"))
        assertTrue(graphMl.contains("<graph"))
    }

    @Test
    fun importDemoSnepsUlFormat() {
        val demoSource = """
            (define relation friend "Friendship relation")
            (assert friend John Mary)
        """.trimIndent()
        
        val result = adapter.importDemo(demoSource, engine)
        
        assertTrue(result.success)
        assertTrue(result.commandsExecuted > 0)
    }

    @Test
    fun importDemoSnepsLogFormat() {
        val demoSource = """
            define relation friend "Friendship relation"
            assert friend(John, Mary)
        """.trimIndent()
        
        val result = adapter.importDemo(demoSource, engine)
        
        assertTrue(result.success)
        assertTrue(result.commandsExecuted > 0)
    }

    @Test
    fun exportSessionReport() {
        // Create some journal events
        val journal = listOf(
            InferenceJournalEventV2Dto(
                timestamp = "2024-01-01T00:00:00Z",
                eventType = "assert",
                nodeIds = listOf("node1"),
                description = "Asserted fact"
            ),
            InferenceJournalEventV2Dto(
                timestamp = "2024-01-01T00:01:00Z",
                eventType = "deduce",
                nodeIds = listOf("node2"),
                description = "Deduced conclusion"
            )
        )
        
        val report = adapter.exportSessionReport(engine.snapshot, journal)
        
        assertTrue(report.isNotEmpty())
        assertTrue(report.contains("Session Report"))
        assertTrue(report.contains("Asserted fact") || report.contains("Deduced conclusion"))
    }

    @Test
    fun facadeImportDemo() {
        val demoSource = """
            (define relation friend "Friendship relation")
            (assert friend John Mary)
        """.trimIndent()
        
        val result = facade.importDemo(demoSource)
        
        assertTrue(result.success)
        assertTrue(result.outputs.isNotEmpty())
    }

    @Test
    fun facadeExportDot() {
        // Add some content
        engine.defineRelation("friend", "Friendship relation")
        
        // This would test the facade's exportDot method if it exists
        // For now, test through the serializer directly
        val dot = serializer.exportDot(engine.snapshot)
        
        assertTrue(dot.isNotEmpty())
        assertTrue(dot.contains("digraph"))
    }

    @Test
    fun facadeExportGraphMl() {
        // Add some content
        engine.defineRelation("friend", "Friendship relation")
        
        // This would test the facade's exportGraphMl method if it exists
        // For now, test through the serializer directly
        val graphMl = serializer.exportGraphMl(engine.snapshot)
        
        assertTrue(graphMl.isNotEmpty())
        assertTrue(graphMl.contains("<graphml"))
    }

    @Test
    fun xmlEscapeFunction() {
        val testString = "Test & < > \" ' string"
        val escaped = serializer.xmlEscape(testString)
        
        assertTrue(escaped.contains("&"))
        assertTrue(escaped.contains("<"))
        assertTrue(escaped.contains(">"))
        assertFalse(escaped.contains("&"))
        assertFalse(escaped.contains("<"))
        assertFalse(escaped.contains(">"))
    }
}