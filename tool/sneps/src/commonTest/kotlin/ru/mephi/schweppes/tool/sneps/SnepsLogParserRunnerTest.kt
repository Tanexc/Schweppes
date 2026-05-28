package ru.mephi.schweppes.tool.sneps

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import ru.mephi.schweppes.tool.sneps.application.service.SnepsEngine
import ru.mephi.schweppes.tool.sneps.application.service.SnepsLogParser
import ru.mephi.schweppes.tool.sneps.application.service.SnepsLogRunner
import ru.mephi.schweppes.tool.sneps.domain.model.SnepsLogCommand

class SnepsLogParserTest {

    @Test
    fun parseAssertCommand() {
        val parser = SnepsLogParser("assert P(a, b)")
        val commands = parser.parseCommands()
        
        assertEquals(1, commands.size)
        assertTrue(commands[0] is SnepsLogCommand.Assert)
        val assertCmd = commands[0] as SnepsLogCommand.Assert
        assertEquals("P", assertCmd.wff.arguments[0].text)
        assertEquals("a", assertCmd.wff.arguments[1].text)
        assertEquals("b", assertCmd.wff.arguments[2].text)
    }

    @Test
    fun parseAskCommand() {
        val parser = SnepsLogParser("ask P(x, y)")
        val commands = parser.parseCommands()
        
        assertEquals(1, commands.size)
        assertTrue(commands[0] is SnepsLogCommand.Ask)
        val askCmd = commands[0] as SnepsLogCommand.Ask
        assertEquals("P", askCmd.wff.arguments[0].text)
        assertEquals("x", askCmd.wff.arguments[1].text)
        assertEquals("y", askCmd.wff.arguments[2].text)
    }

    @Test
    fun parseAskWhCommand() {
        val parser = SnepsLogParser("askwh P(x, y)")
        val commands = parser.parseCommands()
        
        assertEquals(1, commands.size)
        assertTrue(commands[0] is SnepsLogCommand.AskWh)
        val askWhCmd = commands[0] as SnepsLogCommand.AskWh
        assertEquals("P", askWhCmd.wff.arguments[0].text)
        assertEquals("x", askWhCmd.wff.arguments[1].text)
        assertEquals("y", askWhCmd.wff.arguments[2].text)
    }

    @Test
    fun parseDefineFrameCommand() {
        val parser = SnepsLogParser("define frame Person with slots name age")
        val commands = parser.parseCommands()
        
        assertEquals(1, commands.size)
        assertTrue(commands[0] is SnepsLogCommand.DefineFrame)
        val frameCmd = commands[0] as SnepsLogCommand.DefineFrame
        assertEquals("Person", frameCmd.name)
        assertEquals(listOf("name", "age"), frameCmd.slots)
    }

    @Test
    fun parseDefinePathCommand() {
        val parser = SnepsLogParser("define path test-path (compose friend parent)")
        val commands = parser.parseCommands()
        
        assertEquals(1, commands.size)
        assertTrue(commands[0] is SnepsLogCommand.DefinePath)
        val pathCmd = commands[0] as SnepsLogCommand.DefinePath
        assertEquals("test-path", pathCmd.name)
        assertEquals("compose", pathCmd.path.operator)
    }

    @Test
    fun parseMultipleCommands() {
        val parser = SnepsLogParser("""
            assert P(a)
            ask P(x)
            define frame Test with slots s1 s2
        """.trimIndent())
        
        val commands = parser.parseCommands()
        assertEquals(3, commands.size)
        assertTrue(commands[0] is SnepsLogCommand.Assert)
        assertTrue(commands[1] is SnepsLogCommand.Ask)
        assertTrue(commands[2] is SnepsLogCommand.DefineFrame)
    }

    @Test
    fun parseComplexWffExpressions() {
        val parser = SnepsLogParser("assert and(P(a), or(Q(b), R(c)))")
        val commands = parser.parseCommands()
        
        assertEquals(1, commands.size)
        assertTrue(commands[0] is SnepsLogCommand.Assert)
        val assertCmd = commands[0] as SnepsLogCommand.Assert
        assertEquals("and", assertCmd.wff.arguments[0].text)
    }
}

class SnepsLogRunnerTest {
    private val engine = SnepsEngine()
    private val runner = SnepsLogRunner(engine)

    @Test
    fun executeAssertCommand() {
        val result = runner.execute(SnepsLogCommand.Assert(
            SnepsLogCommand.SnepsLogWff.Atomic("P", listOf("a", "b"))
        ))
        
        assertTrue(result.isNotEmpty())
        assertTrue(result.any { it.contains("asserted") || it.contains("Asserted") })
    }

    @Test
    fun executeAskCommand() {
        // First assert some facts
        runner.execute(SnepsLogCommand.Assert(
            SnepsLogCommand.SnepsLogWff.Atomic("P", listOf("a", "b"))
        ))
        
        val result = runner.execute(SnepsLogCommand.Ask(
            SnepsLogCommand.SnepsLogWff.Atomic("P", listOf("a", "b"))
        ))
        
        assertTrue(result.isNotEmpty())
        assertTrue(result.any { it.contains("true") || it.contains("yes") })
    }

    @Test
    fun executeAskWhCommand() {
        // First assert some facts
        runner.execute(SnepsLogCommand.Assert(
            SnepsLogCommand.SnepsLogWff.Atomic("P", listOf("a", "b"))
        ))
        
        val result = runner.execute(SnepsLogCommand.AskWh(
            SnepsLogCommand.SnepsLogWff.Atomic("P", listOf("x", "y")),
            false
        ))
        
        assertTrue(result.isNotEmpty())
        assertTrue(result.any { it.contains("x") && it.contains("y") })
    }

    @Test
    fun executeDefineFrameCommand() {
        val result = runner.execute(SnepsLogCommand.DefineFrame(
            "Person", listOf("name", "age")
        ))
        
        assertTrue(result.isNotEmpty())
        assertTrue(result.any { it.contains("frame") || it.contains("defined") })
    }

    @Test
    fun executeDefinePathCommand() {
        val result = runner.execute(SnepsLogCommand.DefinePath(
            "test-path", 
            SnepsLogCommand.SnepsPath.Compose(
                SnepsLogCommand.SnepsPath.Relation("friend"),
                SnepsLogCommand.SnepsPath.Relation("parent")
            )
        ))
        
        assertTrue(result.isNotEmpty())
        assertTrue(result.any { it.contains("path") || it.contains("defined") })
    }

    @Test
    fun executeModeCommand() {
        val result = runner.execute(SnepsLogCommand.Mode(1))
        
        assertTrue(result.isNotEmpty())
        assertTrue(result.any { it.contains("mode") || it.contains("Mode") })
    }

    @Test
    fun executeResetCommand() {
        val result = runner.execute(SnepsLogCommand.Reset)
        
        assertTrue(result.isNotEmpty())
        assertTrue(result.any { it.contains("reset") || it.contains("Reset") })
    }

    @Test
    fun executeRunCommand() {
        val result = runner.execute(SnepsLogCommand.Run("assert P(a)"))
        
        assertTrue(result.isNotEmpty())
    }

    @Test
    fun executeFullScript() {
        val script = """
            mode 1
            define frame Person with slots name age
            assert Person(name John, age 30)
            ask Person(name x, age y)
        """.trimIndent()
        
        val results = runner.run(script)
        assertTrue(results.isNotEmpty())
    }
}