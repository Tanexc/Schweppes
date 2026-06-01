package ru.mephi.schweppes.tool.sneps.core

import ru.mephi.schweppes.tool.sneps.domain.ScriptExecutionError
import ru.mephi.schweppes.tool.sneps.domain.ScriptExecutionResult
import ru.mephi.schweppes.tool.sneps.graphviz.GraphvizExportMode
import ru.mephi.schweppes.tool.sneps.graphviz.GraphvizExportResult
import ru.mephi.schweppes.tool.sneps.graphviz.educational.SnepsGraphvizExporter

internal class SnepsScriptRunner {
    private val network = SnepsNetwork()

    fun run(script: String): ScriptExecutionResult {
        val parsed = runCatching { SExpressionParser(script).parseAll() }
            .getOrElse { error ->
                return ScriptExecutionResult(
                    outputs = emptyList(),
                    errors = listOf(
                        ScriptExecutionError(
                            lineNumber = 1,
                            input = script.take(200),
                            message = error.message ?: "Parse error"
                        )
                    )
                )
            }

        val outputs = mutableListOf<String>()
        val errors = mutableListOf<ScriptExecutionError>()

        parsed.forEach { expression ->
            runCatching { evaluate(expression) }
                .onSuccess { outputs += it }
                .onFailure { error ->
                    errors += ScriptExecutionError(
                        lineNumber = expression.line,
                        input = expression.render(),
                        message = error.message ?: error.toString()
                    )
                }
        }

        return ScriptExecutionResult(outputs, errors)
    }

    fun graphDot(): String = graphExport(GraphvizExportMode.RAW_INTERNAL).dot

    fun graphExport(mode: GraphvizExportMode): GraphvizExportResult =
        when (mode) {
            GraphvizExportMode.RAW_INTERNAL -> GraphvizExportResult(network.toDot())
            GraphvizExportMode.SEMANTIC_FULL,
            GraphvizExportMode.SEMANTIC_SHORT,
            GraphvizExportMode.FRAME_MODEL -> SnepsGraphvizExporter().export(network.snapshot(), mode)
        }

    private fun evaluate(expression: SExpression): List<String> {
        val list = expression as? SExpression.ListValue ?: return emptyList()
        val command = list.values.firstOrNull()?.symbol()?.lowercase() ?: return emptyList()
        val args = list.values.drop(1)

        return when (command) {
            "resetnet" -> {
                network.reset(resetRelations = args.firstOrNull()?.isTrueSymbol() == true)
                listOf("Net reset")
            }
            "define" -> {
                val relations = args.mapNotNull { it.symbol() }
                network.defineRelations(relations)
                listOf(relations.joinToString(separator = " ", prefix = "(", postfix = ")") { it.uppercase() })
            }
            "undefine" -> {
                val relations = args.mapNotNull { it.symbol() }
                network.undefineRelations(relations)
                listOf("Relations undefined: ${relations.joinToString(" ") { it.uppercase() }}")
            }
            "define-frame" -> {
                val frame = parseFrame(args)
                network.defineFrame(frame)
                listOf("(FRAME ${frame.describe()})")
            }
            "undefine-frame" -> {
                val frameName = args.firstOrNull()?.symbol() ?: error("Frame name expected")
                network.undefineFrame(frameName)
                listOf("Frame undefined: ${frameName.uppercase()}")
            }
            "list-frames" -> {
                listOf(network.frames().joinToString(prefix = "(", postfix = ")") { it.name.uppercase() })
            }
            "describe-frame" -> {
                args.mapNotNull { expression -> expression.symbol()?.let(network::frame) }
                    .map { frame -> "(FRAME ${frame.describe()})" }
            }
            "build" -> listOf(network.build(parseWires(args), asserted = false).asNodeSet())
            "assert", "adopt", "add" -> evaluateAssertNodes(args, forward = command == "add").asNodeSetOutput()
            "deduce" -> network.deduce(parseWirePattern(args)).asNodeSetOutput()
            "find" -> network.find(parseWirePattern(args), assertedOnly = false).asNodeSetOutput()
            "findassert" -> network.find(parseWirePattern(args), assertedOnly = true).asNodeSetOutput()
            "describe", "full-describe", "dump", "surface" -> args.flatMap(::describe)
            "list-nodes" -> network.nodes().map { it.displayName }
            "list-relations" -> listOf(network.relations().joinToString(prefix = "(", postfix = ")") { it.uppercase() })
            "show" -> {
                val mode = args.firstOrNull()
                    ?.symbol()
                    ?.let(GraphvizExportMode::fromToken)
                    ?: GraphvizExportMode.RAW_INTERNAL
                val export = graphExport(mode)
                export.diagnostics.map { diagnostic -> "Diagnostic: $diagnostic" } + export.dot
            }
            else -> listOf("Unsupported SNePS command: ${list.render()}")
        }
    }

    private fun evaluateAssertNodes(args: List<SExpression>, forward: Boolean = false): List<SnepsNode> {
        val node = parseRule(args)
            ?.let { rule -> network.assertRule(rule, parseWires(args)) }
            ?: network.build(parseWires(args), asserted = true)

        if (forward) network.infer()
        return listOf(node)
    }

    private fun describe(expression: SExpression): List<String> {
        val nodes = evaluateNodeSet(expression)
        if (nodes.isEmpty()) return emptyList()
        return nodes.map(SnepsNode::describe) + nodes.asNodeSetOutput()
    }

    private fun evaluateNodeSet(expression: SExpression): List<SnepsNode> =
        when (expression) {
            is SExpression.ListValue -> {
                val command = expression.values.firstOrNull()?.symbol()?.lowercase()
                val args = expression.values.drop(1)
                when (command) {
                    "assert", "adopt", "add" -> evaluateAssertNodes(args)
                    "deduce" -> network.deduce(parseWirePattern(args))
                    "find" -> network.find(parseWirePattern(args), assertedOnly = false)
                    "findassert" -> network.find(parseWirePattern(args), assertedOnly = true)
                    "build" -> listOf(network.build(parseWires(args), asserted = false))
                    else -> emptyList()
                }
            }
            is SExpression.Symbol -> network.node(expression.value)?.let(::listOf).orEmpty()
            is SExpression.Text -> emptyList()
        }

    private fun List<SnepsNode>.asNodeSetOutput(): List<String> =
        listOf(joinToString(prefix = "(", postfix = ")") { it.displayName })

    private fun SnepsNode.asNodeSet(): String = "($displayName)"

    private fun parseRule(args: List<SExpression>): SnepsRule? {
        if (args.firstOrNull()?.symbol()?.lowercase() != "forall") return null

        val body = args.drop(2)
        val antIndex = body.indexOfFirst { it.symbol()?.lowercase() in setOf("ant", "&ant") }
        val cqIndex = body.indexOfFirst { it.symbol()?.lowercase() == "cq" }
        if (antIndex < 0 || cqIndex < 0) return null

        val antecedentExpression = body.getOrNull(antIndex + 1) ?: error("Rule antecedent is empty")
        val consequentExpression = body.getOrNull(cqIndex + 1) ?: error("Rule consequent is empty")

        return SnepsRule(
            antecedents = parsePatternSet(antecedentExpression),
            consequents = parsePatternSet(consequentExpression)
        )
    }

    private fun parsePatternSet(expression: SExpression): List<PatternFact> =
        when (expression) {
            is SExpression.ListValue -> {
                val head = expression.values.firstOrNull()?.symbol()?.lowercase()
                if (head == "build") {
                    val wires = parseWirePattern(expression.values.drop(1))
                    listOf(PatternFact.from(wires))
                } else {
                    expression.values.flatMap(::parsePatternSet)
                }
            }
            else -> emptyList()
        }

    private fun parseWires(args: List<SExpression>): List<SnepsWire> =
        parseWirePattern(args).map { wire ->
            SnepsWire(wire.relation, wire.values.map { value -> value.asNodeName() })
        }

    private fun parseWirePattern(args: List<SExpression>): List<PatternWire> {
        parseFrameApplication(args)?.let { return it }

        val result = mutableListOf<PatternWire>()
        var index = 0

        while (index < args.size) {
            val relation = args[index++].symbol() ?: error("Relation expected")
            val target = args.getOrNull(index++) ?: error("Node expected after $relation")
            val values = when (target) {
                is SExpression.ListValue -> target.values.map(::patternTerm)
                else -> listOf(patternTerm(target))
            }
            result += PatternWire(relation, values)
        }

        return result
    }

    private fun parseFrame(args: List<SExpression>): SnepsCaseFrame {
        val name = args.firstOrNull()?.symbol() ?: error("Frame name expected")
        val relationsExpression = args.getOrNull(1) as? SExpression.ListValue
            ?: error("Frame $name requires relation list")
        val relations = relationsExpression.values.map { expression ->
            expression.symbol() ?: error("Frame relation must be a symbol")
        }
        val description = (args.getOrNull(2) as? SExpression.Text)?.value
        return SnepsCaseFrame(name = name, relations = relations, description = description)
    }

    private fun parseFrameApplication(args: List<SExpression>): List<PatternWire>? {
        val frameName = args.firstOrNull()?.symbol() ?: return null
        val frame = network.frame(frameName) ?: return null
        val argumentExpressions = args.drop(1)
        if (argumentExpressions.size != frame.argumentRelations.size) return null

        val arguments = argumentExpressions.map(::patternTerm)
        return frame.instantiate(arguments)
    }

    private fun patternTerm(expression: SExpression): PatternTerm =
        when (expression) {
            is SExpression.Symbol -> when {
                expression.value.startsWith("*") -> PatternTerm.Variable(expression.value.drop(1))
                expression.value.startsWith("$") -> PatternTerm.Variable(expression.value.drop(1))
                expression.value.startsWith("?") -> PatternTerm.Variable(expression.value.drop(1))
                else -> PatternTerm.Constant(expression.value)
            }
            is SExpression.Text -> PatternTerm.Constant(expression.value)
            is SExpression.ListValue -> PatternTerm.Constant(expression.render())
        }

}
