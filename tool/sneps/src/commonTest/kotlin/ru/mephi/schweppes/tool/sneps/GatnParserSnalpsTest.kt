package ru.mephi.schweppes.tool.sneps

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import ru.mephi.schweppes.tool.sneps.application.service.GatnParser
import ru.mephi.schweppes.tool.sneps.application.service.SnalpsGatnCompatibilityService
import ru.mephi.schweppes.tool.sneps.application.service.SnepsEngine
import ru.mephi.schweppes.tool.sneps.domain.model.GatnGrammar
import ru.mephi.schweppes.tool.sneps.domain.model.GatnState
import ru.mephi.schweppes.tool.sneps.domain.model.GatnArc
import ru.mephi.schweppes.tool.sneps.domain.model.TerminalAction
import ru.mephi.schweppes.tool.sneps.domain.model.SemanticAction

class GatnParserTest {

    @Test
    fun createDefaultMiniGrammar() {
        val grammar = GatnParser.defaultMiniGrammar()
        
        assertNotNull(grammar)
        assertTrue(grammar.states.isNotEmpty())
        assertTrue(grammar.states.any { it.name == "S" })
    }

    @Test
    fun parseSimpleSentence() {
        val grammar = GatnGrammar(
            states = listOf(
                GatnState(
                    name = "S",
                    arcs = listOf(
                        GatnArc(
                            test = TerminalAction("John"),
                            actions = listOf(SemanticAction("person")),
                            nextState = "VP"
                        )
                    )
                ),
                GatnState(
                    name = "VP",
                    arcs = listOf(
                        GatnArc(
                            test = TerminalAction("runs"),
                            actions = listOf(SemanticAction("action")),
                            nextState = "END"
                        )
                    )
                )
            )
        )
        
        val parser = GatnParser(grammar)
        val result = parser.parse(listOf("John", "runs"))
        
        assertTrue(result.success)
        assertTrue(result.trace.isNotEmpty())
    }

    @Test
    fun analyzeToken() {
        val grammar = GatnParser.defaultMiniGrammar()
        val parser = GatnParser(grammar)
        
        val analysis = parser.analyze("John")
        
        assertNotNull(analysis)
        assertTrue(analysis.lemmas.isNotEmpty())
    }

    @Test
    fun generateSurfaceFromParseTree() {
        val grammar = GatnParser.defaultMiniGrammar()
        val parser = GatnParser(grammar)
        
        // Create a simple parse tree
        val parseTree = GatnParser.ParseTreeNode(
            stateName = "S",
            token = "John",
            children = listOf(
                GatnParser.ParseTreeNode("NP", "John", emptyList()),
                GatnParser.ParseTreeNode("VP", "runs", emptyList())
            )
        )
        
        val surface = parser.generateSurface(parseTree)
        
        assertTrue(surface.isNotEmpty())
        assertTrue(surface.contains("John") || surface.contains("runs"))
    }

    @Test
    fun createSimpleSemanticActionHandler() {
        val engine = SnepsEngine()
        val handler = GatnParser.createSimpleSemanticActionHandler(engine)
        
        val result = handler("test", emptyList())
        
        // The handler should return null for empty children
        assertEquals(null, result)
    }
}

class SnalpsGatnCompatibilityServiceTest {
    private val engine = SnepsEngine()
    private val service = SnalpsGatnCompatibilityService(
        GatnParser.defaultMiniGrammar(),
        GatnParser.createSimpleSemanticActionHandler(engine)
    )

    @Test
    fun parseWithSemanticActions() {
        val result = service.parseWithSemanticActions("John runs", engine)
        
        assertTrue(result.success)
        assertTrue(result.parseTree != null || result.trace.isNotEmpty())
    }

    @Test
    fun executeNaturalLanguageCommand() {
        val result = service.executeNaturalLanguageCommand("John runs", engine)
        
        assertTrue(result.success)
        assertTrue(result.output.isNotEmpty())
    }

    @Test
    fun handleComplexSentence() {
        val result = service.executeNaturalLanguageCommand(
            "The quick brown fox jumps over the lazy dog", 
            engine
        )
        
        assertTrue(result.success)
        assertTrue(result.output.isNotEmpty())
    }

    @Test
    fun handleQuestion() {
        val result = service.executeNaturalLanguageCommand(
            "What does John do?", 
            engine
        )
        
        assertTrue(result.success)
        assertTrue(result.output.isNotEmpty())
    }

    @Test
    fun handleNegation() {
        val result = service.executeNaturalLanguageCommand(
            "John does not run", 
            engine
        )
        
        assertTrue(result.success)
        assertTrue(result.output.isNotEmpty())
    }
}