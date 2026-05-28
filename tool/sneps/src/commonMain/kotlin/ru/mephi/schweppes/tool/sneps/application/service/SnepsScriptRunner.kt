package ru.mephi.schweppes.tool.sneps.application.service

import ru.mephi.schweppes.tool.sneps.domain.model.*

class SnepsScriptRunner(private val engine: SnepsEngine) {
    fun run(script: String): ScriptExecutionResult {
        val outputs = mutableListOf<String>()
        val errors = mutableListOf<ScriptExecutionError>()
        val expressions = try {
            SExpressionParser(script).parseAll()
        } catch (error: Throwable) {
            return ScriptExecutionResult(emptyList(), listOf(ScriptExecutionError(1, script.take(200), error.message ?: "Parse error")), engine.snapshot)
        }
        expressions.forEachIndexed { index, expression ->
            try {
                outputs += evaluate(expression)
            } catch (error: Throwable) {
                errors += ScriptExecutionError(index + 1, render(expression), error.message ?: error.toString())
            }
        }
        return ScriptExecutionResult(outputs, errors, engine.snapshot)
    }

    private fun evaluate(expression: SExpression): List<String> {
        val list = expression as? SExpression.ListValue ?: return listOf(render(expression))
        val command = list.values.firstOrNull()?.symbol()?.lowercase() ?: return emptyList()
        val args = list.values.drop(1)
        return when (command) {
            "resetnet", "clearkb" -> {
                engine.reset(resetRelations = args.firstOrNull()?.symbol()?.lowercase() == "t" || command == "clearkb")
                listOf("Knowledge base reset")
            }
            "define" -> {
                args.mapNotNull { it.symbol() }.forEach(engine::defineRelation)
                listOf("Defined relations: ${args.joinToString(" ") { render(it) }}")
            }
            "undefine" -> {
                args.mapNotNull { it.symbol() }.forEach(engine::undefineRelation)
                listOf("Undefined relations: ${args.joinToString(" ") { render(it) }}")
            }
            "build" -> listOf(engine.build(parseWires(args)).id.value)
            "assert" -> evaluateAssert(args, forward = false)
            "add" -> evaluateAssert(args, forward = true)
            "describe" -> args.flatMap { evaluateDescribeArg(it) }
            "dump" -> args.flatMap { evaluateDescribeArg(it) }
            "find", "findassert" -> {
                val found = engine.findMolecular(parseWires(args), assertedOnly = command == "findassert")
                found.map { it.id.value }
            }
            "deduce" -> {
                val atom = parseDeduceAtom(args)
                val found = engine.deduce(atom)
                if (found.isEmpty()) emptyList() else found.map { it.render() }
            }
            "define-path" -> {
                val relation = args.getOrNull(0)?.symbol() ?: error("define-path requires relation")
                val path = parsePath(args.getOrNull(1) ?: error("define-path requires path"))
                engine.definePath(relation, path)
                listOf("Path defined for $relation")
            }
            "set-context" -> {
                val name = args.firstOrNull()?.symbol() ?: error("set-context requires name")
                engine.setContext(name)
                listOf("Current context: $name")
            }
            "set-default-context" -> {
                val name = args.firstOrNull()?.symbol() ?: error("set-default-context requires name")
                engine.setDefaultContext(name)
                listOf("Default context: $name")
            }
            "list-terms", "list-wffs", "describe-terms" -> engine.snapshot.facts.map { it.render() } + engine.snapshot.derivedFacts.map { it.render() }
            "list-contexts" -> engine.snapshot.contexts.map { it.name.value }
            "show" -> listOf(engine.exportGraph().toDot())
            "perform" -> {
                val atom = parseAction(args.firstOrNull() ?: error("perform requires action"))
                engine.perform(atom).output
            }
            "define-frame" -> evaluateDefineFrame(args)
            else -> listOf("Unsupported command '$command' preserved as text: ${render(expression)}")
        }
    }

    private fun evaluateAssert(args: List<SExpression>, forward: Boolean): List<String> {
        val special = parseRuleOrConstraint(args)
        if (special != null) return listOf(special)
        val wires = parseWires(args)
        val node = engine.assertWires(wires)
        return listOf(if (forward) "Added ${node.id.value}!" else "Asserted ${node.id.value}!")
    }

    private fun parseRuleOrConstraint(args: List<SExpression>): String? {
        val first = args.firstOrNull()?.symbol()?.lowercase() ?: return null
        if (first == "forall") {
            val body = args.drop(2)
            val antIndex = body.indexOfFirst { it.symbol()?.lowercase() in setOf("ant", "&ant") }
            val cqIndex = body.indexOfFirst { it.symbol()?.lowercase() == "cq" }
            if (antIndex >= 0 && cqIndex >= 0) {
                val antExpr = body.getOrNull(antIndex + 1) ?: error("rule ant is empty")
                val cqExpr = body.getOrNull(cqIndex + 1) ?: error("rule cq is empty")
                val antecedents = parseAtomSet(antExpr)
                val consequents = parseAtomSet(cqExpr)
                engine.addRule(Rule("rule-${engine.snapshot.rules.size + 1}", antecedents, consequents))
                return "Rule asserted: ${antecedents.joinToString { it.render() }} => ${consequents.joinToString { it.render() }}"
            }
        }
        if (first == "min") {
            val min = args.getOrNull(1)?.symbol()?.toIntOrNull() ?: 0
            val maxIndex = args.indexOfFirst { it.symbol()?.lowercase() == "max" }
            val argIndex = args.indexOfFirst { it.symbol()?.lowercase() == "arg" }
            if (maxIndex >= 0 && argIndex >= 0) {
                val max = args.getOrNull(maxIndex + 1)?.symbol()?.toIntOrNull() ?: min
                val atoms = parseAtomSet(args[argIndex + 1])
                engine.addAndOrConstraint(AndOrConstraint("andor-${engine.snapshot.andOrConstraints.size + 1}", min, max, atoms))
                return "AndOr constraint asserted: min=$min max=$max"
            }
        }
        return null
    }

    private fun evaluateDescribeArg(expression: SExpression): List<String> = when (expression) {
        is SExpression.ListValue -> {
            val command = expression.values.firstOrNull()?.symbol()?.lowercase()
            when (command) {
                "deduce" -> {
                    val found = engine.deduce(parseDeduceAtom(expression.values.drop(1)))
                    if (found.isEmpty()) emptyList() else found.map { it.render() }
                }
                "find", "findassert" -> engine.findMolecular(parseWires(expression.values.drop(1)), assertedOnly = command == "findassert").flatMap { engine.describe(listOf(it.id)) }
                else -> evaluate(expression)
            }
        }
        else -> engine.describe(listOf(NodeId(expression.symbol() ?: render(expression))))
    }

    private fun parseWires(args: List<SExpression>): Map<String, Set<String>> {
        val result = linkedMapOf<String, MutableSet<String>>()
        var index = 0
        while (index < args.size) {
            val relation = args[index++].symbol() ?: error("Relation expected")
            val nodeExpr = args.getOrNull(index++) ?: error("Node expected after $relation")
            val values = when (nodeExpr) {
                is SExpression.ListValue -> nodeExpr.values.map { it.symbolOrText() }
                else -> listOf(nodeExpr.symbolOrText())
            }
            result.getOrPut(relation) { linkedSetOf() }.addAll(values)
        }
        return result
    }

    private fun parseDeduceAtom(args: List<SExpression>): Atom {
        if (args.size == 3 && args[1].symbol()?.lowercase() in setOf("concept", "class")) {
            val predicate = if (args[1].symbol()?.lowercase() == "concept") "instance-of" else "member/class"
            return Atom(predicate, listOf(parseTerm(args[0]), parseTerm(args[2])))
        }
        if (args.size == 3 && args[1].symbol()?.lowercase() == "super-concept") {
            return Atom("ISA", listOf(parseTerm(args[0]), parseTerm(args[2])))
        }
        if (args.size == 3 && args[1].symbol()?.lowercase() == "rel-type") {
            return Atom("frame-instance-of", listOf(parseTerm(args[0]), parseTerm(args[2])))
        }
        val wires = parseWires(args)
        return wiresToAtom(wires)
    }

    private fun wiresToAtom(wires: Map<String, Set<String>>): Atom {
        if (wires.containsKey("instance") && wires.containsKey("concept")) return Atom("instance-of", listOf(Term.Constant(wires.getValue("instance").first()), Term.Constant(wires.getValue("concept").first())))
        if (wires.containsKey("member") && wires.containsKey("class")) return Atom("member/class", listOf(Term.Constant(wires.getValue("member").first()), Term.Constant(wires.getValue("class").first())))
        if (wires.containsKey("sub-concept") && wires.containsKey("super-concept")) return Atom("ISA", listOf(Term.Constant(wires.getValue("sub-concept").first()), Term.Constant(wires.getValue("super-concept").first())))
        if (wires.containsKey("rel-instance") && wires.containsKey("rel-type")) return Atom("frame-instance-of", listOf(Term.Constant(wires.getValue("rel-instance").first()), Term.Constant(wires.getValue("rel-type").first())))
        return Atom(wires.keys.joinToString("/"), wires.values.map { Term.Constant(it.first()) })
    }

    private fun parseAtomSet(expression: SExpression): List<Atom> = when (expression) {
        is SExpression.ListValue -> {
            val command = expression.values.firstOrNull()?.symbol()?.lowercase()
            if (command == "build") listOf(wiresToAtom(parseWires(expression.values.drop(1))))
            else expression.values.flatMap { parseAtomSet(it) }
        }
        else -> listOf(Atom(expression.symbolOrText(), emptyList()))
    }

    private fun parseTerm(expression: SExpression): Term = when (expression) {
        is SExpression.Symbol -> when {
            expression.value.startsWith("$") -> Term.Variable(expression.value.drop(1))
            expression.value.startsWith("*") -> Term.Variable(expression.value.drop(1))
            expression.value.startsWith("?") -> Term.Variable(expression.value.drop(1))
            else -> Term.Constant(expression.value)
        }
        is SExpression.Text -> Term.Constant(expression.value)
        is SExpression.Quoted -> parseTerm(expression.value)
        is SExpression.ListValue -> {
            val functor = expression.values.firstOrNull()?.symbolOrText() ?: "term"
            Term.Compound(functor, expression.values.drop(1).map(::parseTerm))
        }
    }

    private fun parsePath(expression: SExpression): SnepsPath = when (expression) {
        is SExpression.Symbol -> {
            val value = expression.value
            if (value.endsWith("-")) SnepsPath.Unit(UnitPath.Converse(RelationName(value.dropLast(1))))
            else SnepsPath.Unit(UnitPath.Forward(RelationName(value)))
        }
        is SExpression.Text -> SnepsPath.Unit(UnitPath.Forward(RelationName(expression.value)))
        is SExpression.Quoted -> parsePath(expression.value)
        is SExpression.ListValue -> {
            val head = expression.values.firstOrNull()?.symbol()?.lowercase()
            val tail = expression.values.drop(1)
            when (head) {
                "compose" -> SnepsPath.Compose(tail.filterNot { it.symbol() == "!" }.map(::parsePath))
                "converse" -> {
                    val parsed = parsePath(tail.first())
                    SnepsPath.Compose(listOf(parsed)).let { parsed }
                }
                "kstar" -> SnepsPath.KStar(parsePath(tail.first()))
                "kplus" -> SnepsPath.KPlus(parsePath(tail.first()))
                "or" -> SnepsPath.Or(tail.map(::parsePath))
                "and" -> SnepsPath.And(tail.map(::parsePath))
                "not" -> SnepsPath.Not(parsePath(tail.first()))
                "relative-complement" -> SnepsPath.RelativeComplement(parsePath(tail[0]), parsePath(tail[1]))
                "irreflexive-restrict" -> SnepsPath.IrreflexiveRestrict(parsePath(tail.first()))
                else -> SnepsPath.Compose(expression.values.map(::parsePath))
            }
        }
    }

    private fun parseAction(expression: SExpression): Atom = when (expression) {
        is SExpression.ListValue -> {
            val command = expression.values.firstOrNull()?.symbol()?.lowercase()
            if (command == "build") {
                val wires = parseWires(expression.values.drop(1))
                val action = wires["action"]?.firstOrNull() ?: error("action is required")
                val args = wires.entries.filter { it.key.startsWith("object") }.sortedBy { it.key }.flatMap { it.value }.map { Term.Constant(it) }
                Atom(action, args)
            } else Atom(command ?: "act", expression.values.drop(1).map(::parseTerm))
        }
        else -> Atom(expression.symbolOrText(), emptyList())
    }

    private fun evaluateDefineFrame(args: List<SExpression>): List<String> {
        val name = args.firstOrNull()?.symbolOrText() ?: error("frame name required")
        val relations = (args.getOrNull(1) as? SExpression.ListValue)?.values.orEmpty().map { it.symbolOrText() }
        val slots = relations.drop(1).map { FrameSlot(it, ConceptName("Thing"), required = false, many = true) }
        if (engine.snapshot.concepts.none { it.name.value == "Thing" }) engine.registerConcept("Thing", "generic entity")
        engine.defineFrame(name, "SNePSLOG frame $name", slots)
        return listOf("Frame $name defined")
    }

    private fun SExpression.symbol(): String? = (this as? SExpression.Symbol)?.value
    private fun SExpression.symbolOrText(): String = when (this) {
        is SExpression.Symbol -> value
        is SExpression.Text -> value
        is SExpression.Quoted -> "'" + render(value)
        is SExpression.ListValue -> values.joinToString(prefix = "(", postfix = ")") { render(it) }
    }

    private fun render(expression: SExpression): String = when (expression) {
        is SExpression.Symbol -> expression.value
        is SExpression.Text -> "\"${expression.value}\""
        is SExpression.Quoted -> "'" + render(expression.value)
        is SExpression.ListValue -> expression.values.joinToString(prefix = "(", postfix = ")") { render(it) }
    }
}
