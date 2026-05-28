package ru.mephi.schweppes.tool.sneps.application.service

import ru.mephi.schweppes.tool.sneps.dto.DemoReplayDto
import ru.mephi.schweppes.tool.sneps.dto.DemoReplayStepDto

class DemoReplayService(private val runner: SnepsScriptRunner) {
    fun replay(script: String): DemoReplayDto {
        val expressions = SExpressionParser(script).parseAll()
        val steps = expressions.mapIndexed { index, expression ->
            val rendered = render(expression)
            val result = runner.run(rendered)
            DemoReplayStepDto(index + 1, rendered, result.outputs, result.errors.map { it.message })
        }
        return DemoReplayDto(steps)
    }

    private fun render(expression: SExpression): String = when (expression) {
        is SExpression.Symbol -> expression.value
        is SExpression.Text -> "\"${expression.value}\""
        is SExpression.ListValue -> expression.values.joinToString(prefix = "(", postfix = ")") { render(it) }
        is SExpression.Quoted -> "'" + render(expression.value)
    }
}
