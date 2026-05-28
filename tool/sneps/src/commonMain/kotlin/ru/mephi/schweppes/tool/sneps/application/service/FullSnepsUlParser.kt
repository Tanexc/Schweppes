package ru.mephi.schweppes.tool.sneps.application.service

import ru.mephi.schweppes.tool.sneps.domain.model.*

class FullSnepsUlParser(private val source: String) {
    fun parseCommands(): List<SnepsUlCommand> = SExpressionParser(source).parseAll().map(::toCommand)

    private fun toCommand(expression: SExpression): SnepsUlCommand {
        val list = expression as? SExpression.ListValue ?: return SnepsUlCommand.Raw(render(expression), emptyList())
        val name = list.values.firstOrNull()?.symbol()?.lowercase() ?: return SnepsUlCommand.Raw(render(expression), emptyList())
        val args = list.values.drop(1)
        return when (name) {
            "define" -> SnepsUlCommand.DefineRelations(args.map { it.symbolOrText() })
            "undefine" -> SnepsUlCommand.UndefineRelations(args.map { it.symbolOrText() })
            "resetnet", "clearkb" -> SnepsUlCommand.ResetNet(resetRelations = args.firstOrNull()?.symbol()?.lowercase() == "t" || name == "clearkb")
            "build" -> SnepsUlCommand.Build(parseWires(args))
            "assert" -> SnepsUlCommand.Assert(parseWires(args), context = parseContext(args), forward = false)
            "add" -> SnepsUlCommand.Assert(parseWires(args), context = parseContext(args), forward = true)
            "erase" -> SnepsUlCommand.Erase(args.map { it.symbolOrText() }, silent = false)
            "silent-erase" -> SnepsUlCommand.Erase(args.map { it.symbolOrText() }, silent = true)
            "find" -> SnepsUlCommand.Find(parsePathConstraints(args), assertedOnly = false)
            "findassert" -> SnepsUlCommand.Find(parsePathConstraints(args), assertedOnly = true)
            "deduce" -> SnepsUlCommand.Deduce(parseAtomSpec(args), DeduceMode.Both, parseDeduceLimit(args))
            "deducetrue" -> SnepsUlCommand.Deduce(parseAtomSpec(args), DeduceMode.TrueOnly, parseDeduceLimit(args))
            "deducefalse" -> SnepsUlCommand.Deduce(parseAtomSpec(args), DeduceMode.FalseOnly, parseDeduceLimit(args))
            "deducewh" -> SnepsUlCommand.Deduce(parseAtomSpec(args), DeduceMode.Wh, parseDeduceLimit(args))
            "deducewhnot" -> SnepsUlCommand.Deduce(parseAtomSpec(args), DeduceMode.WhNot, parseDeduceLimit(args))
            "describe" -> SnepsUlCommand.Describe(args.map(::toExpression), full = false)
            "full-describe" -> SnepsUlCommand.Describe(args.map(::toExpression), full = true)
            "dump" -> SnepsUlCommand.Dump(args.map(::toExpression))
            "define-path" -> SnepsUlCommand.DefinePath(args.getOrNull(0)?.symbolOrText() ?: error("define-path requires relation"), parsePath(args.getOrNull(1) ?: error("define-path requires path")))
            "undefine-path" -> SnepsUlCommand.UndefinePath(args.firstOrNull()?.symbolOrText() ?: error("undefine-path requires relation"))
            "set-context" -> SnepsUlCommand.SetContext(args.firstOrNull()?.symbolOrText() ?: error("set-context requires name"), args.drop(1).map { it.symbolOrText() })
            "set-default-context" -> SnepsUlCommand.SetDefaultContext(args.firstOrNull()?.symbolOrText() ?: error("set-default-context requires name"))
            "add-to-context" -> SnepsUlCommand.AddToContext(args.firstOrNull()?.symbolOrText() ?: error("add-to-context requires name"), args.drop(1).flatMap(::flattenSymbols))
            "remove-from-context" -> SnepsUlCommand.RemoveFromContext(args.firstOrNull()?.symbolOrText() ?: error("remove-from-context requires name"), args.drop(1).flatMap(::flattenSymbols))
            "demo" -> SnepsUlCommand.Demo(args.firstOrNull()?.symbolOrText(), parsePause(args.getOrNull(1)?.symbolOrText()))
            "intext" -> SnepsUlCommand.InText(args.firstOrNull()?.symbolOrText() ?: error("intext requires file"))
            "outnet" -> SnepsUlCommand.OutNet(args.firstOrNull()?.symbolOrText() ?: error("outnet requires file"))
            "innet" -> SnepsUlCommand.InNet(args.firstOrNull()?.symbolOrText() ?: error("innet requires file"))
            "show" -> SnepsUlCommand.Show(args.map(::toExpression))
            "perform" -> SnepsUlCommand.Perform(parseAtomSpec(args))
            "activate", "activate!" -> SnepsUlCommand.Activate(args.map(::toExpression))
            "clear-infer", "clear-infer-all" -> SnepsUlCommand.ClearInfer
            "list-contexts" -> SnepsUlCommand.ListContexts
            "list-nodes" -> SnepsUlCommand.ListNodes
            else -> SnepsUlCommand.Raw(name, args.map(::toExpression))
        }
    }

    private fun parseWires(args: List<SExpression>): List<SnepsWireSpec> {
        val result = mutableListOf<SnepsWireSpec>()
        var i = 0
        while (i < args.size) {
            val token = args[i].symbol()?.lowercase()
            if (token == ":context") break
            val relation = args[i++].symbolOrText()
            if (i >= args.size) break
            result += SnepsWireSpec(relation, flattenExpressions(args[i++]))
        }
        return result
    }

    private fun parsePathConstraints(args: List<SExpression>): List<SnepsPathConstraint> {
        val result = mutableListOf<SnepsPathConstraint>()
        var i = 0
        while (i < args.size) {
            val path = parsePath(args[i++])
            if (i >= args.size) break
            result += SnepsPathConstraint(path, toExpression(args[i++]))
        }
        return result
    }

    private fun parseAtomSpec(args: List<SExpression>): SnepsAtomSpec {
        val useful = args.dropWhile { it.symbol()?.toIntOrNull() != null }.filterNot { it.symbol()?.lowercase()?.startsWith(":context") == true }
        if (useful.size == 1 && useful[0] is SExpression.ListValue) {
            val inner = useful[0] as SExpression.ListValue
            val head = inner.values.firstOrNull()?.symbolOrText() ?: "term"
            return SnepsAtomSpec(head, inner.values.drop(1).map(::toExpression))
        }
        val wires = parseWires(useful)
        return when {
            wires.size == 1 -> SnepsAtomSpec(wires[0].relation, wires[0].targets)
            wires.isNotEmpty() -> SnepsAtomSpec(wires.joinToString("/") { it.relation }, wires.flatMap { it.targets })
            else -> SnepsAtomSpec("empty", emptyList())
        }
    }

    private fun parseDeduceLimit(args: List<SExpression>): DeduceLimit? {
        val first = args.firstOrNull()?.symbol() ?: return null
        return first.toIntOrNull()?.let { DeduceLimit(positive = it) }
    }

    private fun parseContext(args: List<SExpression>): String? {
        val index = args.indexOfFirst { it.symbol()?.lowercase() == ":context" }
        return if (index >= 0) args.getOrNull(index + 1)?.symbolOrText() else null
    }

    private fun parsePause(value: String?): DemoPauseMode = when (value?.lowercase()) {
        "t", "b" -> DemoPauseMode.Before
        "bv" -> DemoPauseMode.BeforeVerbose
        "a" -> DemoPauseMode.After
        "av" -> DemoPauseMode.AfterVerbose
        else -> DemoPauseMode.None
    }

    private fun flattenExpressions(expression: SExpression): List<SnepsUlExpression> = when (expression) {
        is SExpression.ListValue -> expression.values.map(::toExpression)
        is SExpression.Quoted -> flattenExpressions(expression.value)
        else -> listOf(toExpression(expression))
    }

    private fun flattenSymbols(expression: SExpression): List<String> = when (expression) {
        is SExpression.ListValue -> expression.values.flatMap(::flattenSymbols)
        is SExpression.Quoted -> flattenSymbols(expression.value)
        else -> listOf(expression.symbolOrText())
    }

    private fun parsePath(expression: SExpression): SnepsPath = when (expression) {
        is SExpression.Quoted -> parsePath(expression.value)
        is SExpression.Symbol -> {
            val value = expression.value
            when {
                value.endsWith("-") -> SnepsPath.Unit(UnitPath.Converse(RelationName(value.dropLast(1))))
                value == "asserted" -> SnepsPath.Unit(UnitPath.Forward(RelationName("asserted")))
                else -> SnepsPath.Unit(UnitPath.Forward(RelationName(value)))
            }
        }
        is SExpression.Text -> SnepsPath.Unit(UnitPath.Forward(RelationName(expression.value)))
        is SExpression.ListValue -> {
            val head = expression.values.firstOrNull()?.symbol()?.lowercase()
            val tail = expression.values.drop(1)
            when (head) {
                "compose" -> SnepsPath.Compose(tail.filterNot { it.symbol() == "!" }.map(::parsePath))
                "converse" -> SnepsPath.Compose(tail.map(::parsePath).reversed())
                "kstar", "*" -> SnepsPath.KStar(parsePath(tail.first()))
                "kplus" -> SnepsPath.KPlus(parsePath(tail.first()))
                "or", "+" -> SnepsPath.Or(tail.map(::parsePath))
                "and", "&" -> SnepsPath.And(tail.map(::parsePath))
                "not" -> SnepsPath.Not(parsePath(tail.first()))
                "relative-complement", "-" -> SnepsPath.RelativeComplement(parsePath(tail[0]), parsePath(tail[1]))
                "irreflexive-restrict" -> SnepsPath.IrreflexiveRestrict(parsePath(tail.first()))
                "exception" -> SnepsPath.RelativeComplement(parsePath(tail[0]), parsePath(tail[1]))
                "asserted" -> SnepsPath.Compose(tail.map(::parsePath)) // asserted marker — path semantics handled by evaluator
                "domain-restrict" -> SnepsPath.DomainRestrict(parsePath((tail[0] as SExpression.ListValue).values[0]), NodeId((tail[0] as SExpression.ListValue).values[1].symbolOrText()), parsePath(tail[1]))
                "range-restrict" -> SnepsPath.RangeRestrict(parsePath(tail[0]), parsePath((tail[1] as SExpression.ListValue).values[0]), NodeId((tail[1] as SExpression.ListValue).values[1].symbolOrText()))
                else -> SnepsPath.Compose(expression.values.map(::parsePath))
            }
        }
    }

    private fun toExpression(expression: SExpression): SnepsUlExpression = when (expression) {
        is SExpression.Symbol -> when {
            expression.value.startsWith("?") -> SnepsUlExpression.Variable(expression.value.drop(1), SnepsVariableKind.Query)
            expression.value.startsWith("$") -> SnepsUlExpression.Variable(expression.value.drop(1), SnepsVariableKind.Pattern)
            expression.value.startsWith("#") -> SnepsUlExpression.Variable(expression.value.drop(1), SnepsVariableKind.Base)
            expression.value.startsWith("*") -> SnepsUlExpression.Variable(expression.value.drop(1), SnepsVariableKind.Dereference)
            else -> SnepsUlExpression.Symbol(expression.value)
        }
        is SExpression.Text -> SnepsUlExpression.Text(expression.value)
        is SExpression.ListValue -> {
            val head = expression.values.firstOrNull()?.symbol()
            if (head != null) SnepsUlExpression.CommandCall(head, expression.values.drop(1).map(::toExpression))
            else SnepsUlExpression.NodeSet(expression.values.map(::toExpression))
        }
        is SExpression.Quoted -> toExpression(expression.value)
    }

    private fun SExpression.symbol(): String? = (this as? SExpression.Symbol)?.value
    private fun SExpression.symbolOrText(): String = when (this) {
        is SExpression.Symbol -> value
        is SExpression.Text -> value
        is SExpression.ListValue -> values.joinToString(prefix = "(", postfix = ")") { render(it) }
        is SExpression.Quoted -> "'" + render(value)
    }

    private fun render(expression: SExpression): String = when (expression) {
        is SExpression.Symbol -> expression.value
        is SExpression.Text -> "\"${expression.value}\""
        is SExpression.ListValue -> expression.values.joinToString(prefix = "(", postfix = ")") { render(it) }
        is SExpression.Quoted -> "'" + render(expression.value)
    }
}
