package ru.mephi.schweppes.tool.sneps

interface SnepsTool {
    fun runScript(script: String): List<String>
}

class DefaultSnepsTool : SnepsTool {
    private val runner = SnepsScriptRunner()

    override fun runScript(script: String): List<String> =
        runner.run(script).toOutputLines()
}
