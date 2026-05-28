package ru.mephi.schweppes.tool.sneps

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import ru.mephi.schweppes.tool.sneps.application.service.SnepsEngine
import ru.mephi.schweppes.tool.sneps.application.service.SnepsLogCompatibilityService
import ru.mephi.schweppes.tool.sneps.domain.model.SnepsLogCommand

class SnepsLogCompatibilityServiceTest {
    private val engine = SnepsEngine()
    private val service = SnepsLogCompatibilityService(engine)

    @Test
    fun executeAssertCommand() {
        val command = SnepsLogCommand.Assert(
            SnepsLogCommand.SnepsLogWff.Atomic("P", listOf("a", "b"))
        )
        
        val result = service.execute(command)
        
        assertTrue(result.output.isNotEmpty())
        assertTrue(result.output.any { it.contains("asserted") || it.contains("Asserted") })
    }

    @Test
    fun executeAskCommand() {
        // First assert some facts
        service.execute(SnepsLogCommand.Assert(
            SnepsLogCommand.SnepsLogWff.Atomic("P", listOf("a", "b"))
        ))
        
        val command = SnepsLogCommand.Ask(
            SnepsLogCommand.SnepsLogWff.Atomic("P", listOf("a", "b"))
        )
        
        val result = service.execute(command)
        
        assertTrue(result.output.isNotEmpty())
        assertTrue(result.output.any { it.contains("true") || it.contains("yes") })
    }

    @Test
    fun executeAskWhCommand() {
        // First assert some facts
        service.execute(SnepsLogCommand.Assert(
            SnepsLogCommand.SnepsLogWff.Atomic("P", listOf("a", "b"))
        ))
        
        val command = SnepsLogCommand.AskWh(
            SnepsLogCommand.SnepsLogWff.Atomic("P", listOf("x", "y")),
            false
        )
        
        val result = service.execute(command)
        
        assertTrue(result.output.isNotEmpty())
        assertTrue(result.output.any { it.contains("x") && it.contains("y") })
    }

    @Test
    fun executeDefineFrameCommand() {
        val command = SnepsLogCommand.DefineFrame(
            "Person", listOf("name", "age")
        )
        
        val result = service.execute(command)
        
        assertTrue(result.output.isNotEmpty())
        assertTrue(result.output.any { it.contains("frame") || it.contains("defined") })
    }

    @Test
    fun executeDefinePathCommand() {
        val command = SnepsLogCommand.DefinePath(
            "test-path", 
            SnepsLogCommand.SnepsPath.Compose(
                SnepsLogCommand.SnepsPath.Relation("friend"),
                SnepsLogCommand.SnepsPath.Relation("parent")
            )
        )
        
        val result = service.execute(command)
        
        assertTrue(result.output.isNotEmpty())
        assertTrue(result.output.any { it.contains("path") || it.contains("defined") })
    }

    @Test
    fun executeModeCommand() {
        val command = SnepsLogCommand.Mode(1)
        
        val result = service.execute(command)
        
        assertTrue(result.output.isNotEmpty())
        assertTrue(result.output.any { it.contains("mode") || it.contains("Mode") })
    }

    @Test
    fun executeResetCommand() {
        val command = SnepsLogCommand.Reset
        
        val result = service.execute(command)
        
        assertTrue(result.output.isNotEmpty())
        assertTrue(result.output.any { it.contains("reset") || it.contains("Reset") })
    }

    @Test
    fun executeRunCommand() {
        val command = SnepsLogCommand.Run("assert P(a)")
        
        val result = service.execute(command)
        
        assertTrue(result.output.isNotEmpty())
    }

    @Test
    fun wffToAtomConversion() {
        val wff = SnepsLogCommand.SnepsLogWff.Atomic("P", listOf("a", "b"))
        val atom = wff.toAtom()
        
        assertEquals("P", atom.predicate)
        assertEquals(2, atom.arguments.size)
        assertEquals("a", atom.arguments[0].text)
        assertEquals("b", atom.arguments[1].text)
    }

    @Test
    fun wffToAtomTermConversion() {
        val wff = SnepsLogCommand.SnepsLogWff.Atomic("P", listOf("a", "b"))
        val term = wff.toAtomTerm()
        
        assertTrue(term is SnepsLogCommand.SnepsLogWff.Atomic)
        val atomicTerm = term as SnepsLogCommand.SnepsLogWff.Atomic
        assertEquals("P", atomicTerm.arguments[0])
        assertEquals("a", atomicTerm.arguments[1])
        assertEquals("b", atomicTerm.arguments[2])
    }
}