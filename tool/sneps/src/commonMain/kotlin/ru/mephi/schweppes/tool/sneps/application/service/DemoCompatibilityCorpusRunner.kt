package ru.mephi.schweppes.tool.sneps.application.service

import ru.mephi.schweppes.tool.sneps.domain.model.*

class DemoCompatibilityCorpusRunner(
    private val engineFactory: () -> SnepsEngine = { SnepsEngine() }
) {
    fun run(demos: Map<String, String>): CompatibilityReport {
        val results = demos.map { (name, source) -> runOne(name, source) }
        return CompatibilityReport(
            total = results.size,
            passed = results.count { it.status == CompatibilityStatus.Passed },
            failed = results.count { it.status == CompatibilityStatus.Failed },
            skipped = results.count { it.status == CompatibilityStatus.Skipped },
            results = results
        )
    }

    fun runOne(name: String, source: String): DemoCompatibilityResult {
        val engine = engineFactory()
        val runner = FullSnepsUlRunner(engine)
        val commands = try {
            FullSnepsUlParser(stripDemoControls(source)).parseCommands()
        } catch (error: Throwable) {
            return DemoCompatibilityResult(name, CompatibilityStatus.Failed, 0, listOf("Parser error: ${error.message}"))
        }
        val outputs = commands.map(runner::execute)
        val errors = outputs.flatMap { it.errors }
        val unsupported = outputs.flatMap { it.output }.filter { it.contains("unsupported", ignoreCase = true) || it.contains("requires external", ignoreCase = true) }
        val status = when {
            errors.isEmpty() && unsupported.isEmpty() -> CompatibilityStatus.Passed
            errors.isEmpty() && unsupported.isNotEmpty() -> CompatibilityStatus.PartiallyPassed
            else -> CompatibilityStatus.Failed
        }
        return DemoCompatibilityResult(name, status, commands.size, errors, unsupported)
    }

    private fun stripDemoControls(source: String): String = source.lineSequence()
        .filterNot { line -> line.trim().lowercase().startsWith("dc-") }
        .joinToString("\n")
}
