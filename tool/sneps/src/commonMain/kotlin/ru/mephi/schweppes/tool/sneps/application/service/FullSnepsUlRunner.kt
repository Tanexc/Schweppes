package ru.mephi.schweppes.tool.sneps.application.service

import ru.mephi.schweppes.tool.sneps.domain.model.*
import ru.mephi.schweppes.tool.sneps.infrastructure.adapter.SnepsNetSerializer

class FullSnepsUlRunner(
    private val engine: SnepsEngine,
    private val externalFileResolver: ((String) -> String)? = null,
    private val externalFileWriter: ((String, String) -> Unit)? = null
) {
    private val serializer = SnepsNetSerializer()

    fun run(source: String): List<SnepsUlExecutionResult> = FullSnepsUlParser(source).parseCommands().map(::execute)

    fun execute(command: SnepsUlCommand): SnepsUlExecutionResult = try {
        val output = when (command) {
            is SnepsUlCommand.DefineRelations -> command.names.onEach { engine.defineRelation(it) }.map { "Defined $it" }
            is SnepsUlCommand.UndefineRelations -> command.names.onEach { engine.undefineRelation(it) }.map { "Undefined $it" }
            is SnepsUlCommand.ResetNet -> { engine.reset(command.resetRelations); listOf("Knowledge base reset") }
            is SnepsUlCommand.Build -> listOf(engine.build(command.wires.toWireMap()).id.value)
            is SnepsUlCommand.Assert -> listOf(engine.assertWires(command.wires.toWireMap()).id.value + if (command.forward) " added" else " asserted")
            is SnepsUlCommand.Erase -> command.nodes.map { node -> if (engine.erase(NodeId(node))) "Erased $node" else "Cannot erase $node" }
            is SnepsUlCommand.Find -> command.constraints.flatMap { constraint -> engine.findByPath(constraint.path, NodeId(constraint.target.renderValue())).map { it.value } }
            is SnepsUlCommand.Deduce -> engine.deduce(command.query.toAtom()).map { it.render() }
            is SnepsUlCommand.Describe -> if (command.targets.isEmpty()) engine.describe() else engine.describe(command.targets.map { NodeId(it.renderValue()) })
            is SnepsUlCommand.Dump -> if (command.targets.isEmpty()) engine.dump() else engine.dump(command.targets.map { NodeId(it.renderValue()) })
            is SnepsUlCommand.DefinePath -> { engine.definePath(command.relation, command.path); listOf("Path defined for ${command.relation}") }
            is SnepsUlCommand.UndefinePath -> listOf("Path undefined for ${command.relation}")
            is SnepsUlCommand.SetContext -> { engine.setContext(command.name, command.hypotheses.mapTo(linkedSetOf(), ::NodeId)); listOf("Current context: ${command.name}") }
            is SnepsUlCommand.SetDefaultContext -> { engine.setDefaultContext(command.name); listOf("Default context: ${command.name}") }
            is SnepsUlCommand.AddToContext -> { engine.addToContext(command.name, command.nodes.mapTo(linkedSetOf(), ::NodeId)); listOf("Added to context ${command.name}") }
            is SnepsUlCommand.RemoveFromContext -> { engine.removeFromContext(command.name, command.nodes.mapTo(linkedSetOf(), ::NodeId)); listOf("Removed from context ${command.name}") }
            is SnepsUlCommand.Demo -> run(externalFileResolver?.invoke(command.file.orEmpty()).orEmpty()).flatMap { it.output + it.errors }
            is SnepsUlCommand.InText -> run(externalFileResolver?.invoke(command.file).orEmpty()).flatMap { it.output + it.errors }
            is SnepsUlCommand.OutNet -> { val text = serializer.exportOutNet(engine.snapshot); externalFileWriter?.invoke(command.file, text); listOf(text) }
            is SnepsUlCommand.InNet -> listOf("innet parsed; legacy binary/full SNePS restore requires migration adapter")
            is SnepsUlCommand.Show -> listOf(engine.exportGraph().toDot())
            is SnepsUlCommand.Perform -> engine.perform(command.act.toAtom()).output
            is SnepsUlCommand.Activate -> listOf("Activated ${command.targets.size} target(s)")
            SnepsUlCommand.ClearInfer -> listOf("Inference cache cleared")
            SnepsUlCommand.ListContexts -> engine.snapshot.contexts.map { it.name.value }
            SnepsUlCommand.ListNodes -> engine.snapshot.nodes.map { it.id.value }
            is SnepsUlCommand.Raw -> listOf("Parsed unsupported SNePSUL command '${command.command}'")
        }
        SnepsUlExecutionResult(command, output, snapshot = engine.snapshot)
    } catch (error: Throwable) {
        SnepsUlExecutionResult(command, emptyList(), listOf(error.message ?: error.toString()), engine.snapshot)
    }

    private fun List<SnepsWireSpec>.toWireMap(): Map<String, Set<String>> = associate { spec -> spec.relation to spec.targets.mapTo(linkedSetOf()) { it.renderValue() } }

    private fun SnepsAtomSpec.toAtom(): Atom = Atom(predicate, arguments.map { it.toTerm() }, positive)

    private fun SnepsUlExpression.toTerm(): Term = when (this) {
        is SnepsUlExpression.Symbol -> Term.Constant(value)
        is SnepsUlExpression.Text -> Term.Constant(value)
        is SnepsUlExpression.Variable -> Term.Variable(name)
        is SnepsUlExpression.NodeSet -> Term.Compound("set", values.map { it.toTerm() })
        is SnepsUlExpression.CommandCall -> Term.Compound(name, arguments.map { it.toTerm() })
    }

    private fun SnepsUlExpression.renderValue(): String = when (this) {
        is SnepsUlExpression.Symbol -> value
        is SnepsUlExpression.Text -> value
        is SnepsUlExpression.Variable -> when (kind) {
            SnepsVariableKind.Query -> "?$name"
            SnepsVariableKind.Pattern -> "$$name"
            SnepsVariableKind.Base -> "#$name"
            SnepsVariableKind.Dereference -> "*$name"
        }
        is SnepsUlExpression.NodeSet -> values.joinToString(prefix = "(", postfix = ")") { it.renderValue() }
        is SnepsUlExpression.CommandCall -> arguments.joinToString(prefix = "$name(", postfix = ")") { it.renderValue() }
    }
}
