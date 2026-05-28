package ru.mephi.schweppes.tool.sneps.application.service

import ru.mephi.schweppes.tool.sneps.domain.model.*

class SnepsLogCompatibilityService(private val engine: SnepsEngine) {
    private var mode: SnepsLogMode = SnepsLogMode.Mode1
    private val frameDefinitions = linkedMapOf<String, SnepsLogCommand.DefineFrame>()
    private val wffNames = linkedMapOf<String, SnepsLogWff>()
    private var wffSeq = 1

    fun execute(source: String): List<SnepsLogExecutionResult> = SnepsLogParser(source).parseCommands().map(::execute)

    fun execute(command: SnepsLogCommand): SnepsLogExecutionResult {
        val output = when (command) {
            is SnepsLogCommand.AssertWff -> assertWff(command.wff, command.activate)
            is SnepsLogCommand.Ask -> ask(command.wff, command.positiveLimit)
            is SnepsLogCommand.AskIfNot -> ask(SnepsLogWff.Negated(command.wff), null)
            is SnepsLogCommand.AskWh -> askWh(command.wff, false)
            is SnepsLogCommand.AskWhNot -> askWh(command.wff, true)
            is SnepsLogCommand.Activate -> {
                val atom = command.wff.toAtom()
                engine.deduce(atom).map { it.render() }
            }
            is SnepsLogCommand.ActivateBang -> {
                val atom = command.wff.toAtom()
                engine.assertFact(atom)
                engine.deduce(atom).map { it.render() }
            }
            SnepsLogCommand.ClearInfer -> {
                engine.clearInferenceCache()
                listOf("Inference cache cleared")
            }
            SnepsLogCommand.ClearKb -> { engine.reset(resetRelations = true); listOf("Knowledge Base Cleared") }
            is SnepsLogCommand.DefineFrame -> {
                frameDefinitions[command.name] = command
                val slots = command.relations.drop(1).map { FrameSlot(it, ConceptName("Thing"), required = false, many = true) }
                if (engine.snapshot.concepts.none { it.name.value == "Thing" }) engine.registerConcept("Thing", "generic SNePSLOG term")
                engine.defineFrame(command.name, command.gloss ?: "SNePSLOG frame ${command.name}", slots, command.gloss ?: command.name)
                listOf("Frame ${command.name} defined in $mode")
            }
            is SnepsLogCommand.DefinePath -> { engine.definePath(command.relation, command.path); listOf("Path ${command.relation} defined") }
            is SnepsLogCommand.DescribeTerms -> {
                val terms = engine.snapshot.facts.flatMap { it.arguments } + engine.snapshot.derivedFacts.flatMap { it.arguments }
                terms.distinctBy { it.render() }.map { it.render() }
            }
            SnepsLogCommand.ListTerms -> engine.snapshot.facts.map { it.render() } + engine.snapshot.derivedFacts.map { it.render() }
            SnepsLogCommand.ListWffs -> engine.snapshot.facts.mapIndexed { index, atom -> "wff${index + 1}!: ${atom.render()}" }
            is SnepsLogCommand.SetContext -> {
                engine.setCurrentContext(command.contextName)
                listOf("Context set to ${command.contextName}")
            }
            is SnepsLogCommand.AddToContext -> {
                val atom = command.wff.toAtom()
                engine.addToContext(command.contextName, atom)
                listOf("Added ${atom.render()} to context ${command.contextName}")
            }
            is SnepsLogCommand.RemoveFromContext -> {
                val atom = command.wff.toAtom()
                engine.removeFromContext(command.contextName, atom)
                listOf("Removed ${atom.render()} from context ${command.contextName}")
            }
            is SnepsLogCommand.SetDefaultContext -> {
                engine.setDefaultContext(command.contextName)
                listOf("Default context set to ${command.contextName}")
            }
            is SnepsLogCommand.SetMode -> { mode = command.mode; if (!command.preserveRelations) engine.reset(resetRelations = true); listOf("SNePSLOG mode set to $mode") }
            SnepsLogCommand.SetMode1 -> { mode = SnepsLogMode.Mode1; engine.reset(resetRelations = true); listOf("SNePSLOG mode set to Mode1") }
            SnepsLogCommand.SetMode2 -> { mode = SnepsLogMode.Mode2; engine.reset(resetRelations = true); listOf("SNePSLOG mode set to Mode2") }
            SnepsLogCommand.SetMode3 -> { mode = SnepsLogMode.Mode3; engine.reset(resetRelations = true); listOf("SNePSLOG mode set to Mode3") }
            is SnepsLogCommand.Show -> listOf(engine.exportGraph().toDot())
            is SnepsLogCommand.Perform -> engine.perform(command.act.toAtom()).output
            SnepsLogCommand.Normal -> listOf("Normal mode activated")
            SnepsLogCommand.Expert -> listOf("Expert mode activated")
            SnepsLogCommand.Unlabeled -> listOf("Unlabeled mode activated")
            is SnepsLogCommand.Load -> listOf("load requires external file resolver: ${command.filePath}")
            is SnepsLogCommand.RawSnepsUl -> SnepsScriptRunner(engine).run(command.source).outputs
        }
        return SnepsLogExecutionResult(command, output, engine.snapshot)
    }

    private fun assertWff(wff: SnepsLogWff, activate: Boolean): List<String> {
        val atom = wff.toAtom()
        engine.assertFact(atom)
        val name = "wff${wffSeq++}"
        wffNames[name] = wff
        return if (activate) engine.deduce(atom).map { it.render() }.ifEmpty { listOf("$name!: ${atom.render()}") }
        else listOf("$name!: ${atom.render()}")
    }

    private fun ask(wff: SnepsLogWff, limit: Int?): List<String> {
        val atom = wff.toAtom()
        return engine.deduce(atom, limit).map { it.render() }
    }

    private fun askWh(wff: SnepsLogWff, askNot: Boolean): List<String> {
        val atom = wff.toAtom().copy(positive = !askNot)
        return engine.askWh(atom).map { substitution ->
            substitution.bindings.entries.joinToString(prefix = "{", postfix = "}") { (name, term) -> "?$name=${term.render()}" }
        }
    }

    private fun SnepsLogWff.toAtom(): Atom = when (this) {
        is SnepsLogWff.Atomic -> translateAtomic(this)
        is SnepsLogWff.Variable -> Atom("variable", listOf(Term.Variable(name)))
        is SnepsLogWff.Negated -> value.toAtom().copy(positive = false)
        is SnepsLogWff.Infix -> Atom(operator.name.lowercase(), terms.map { Term.Compound(it.toAtom().predicate, it.toAtom().arguments) })
        is SnepsLogWff.Entailment -> {
            val rule = Rule(
                name = "snepslog-rule-${engine.snapshot.rules.size + 1}",
                antecedents = antecedents.map { it.toAtom() },
                consequents = consequents.map { it.toAtom() },
                kind = when (kind) {
                    SnepsLogEntailmentKind.AndEntailment -> RuleKind.AndEntailment
                    SnepsLogEntailmentKind.OrEntailment -> RuleKind.OrEntailment
                    SnepsLogEntailmentKind.NumericalEntailment -> RuleKind.NumericalEntailment
                    SnepsLogEntailmentKind.BiConditional -> RuleKind.AndEntailment
                }
            )
            engine.addRule(rule)
            Atom("rule", listOf(Term.Constant(rule.name)))
        }
        is SnepsLogWff.AndOr -> {
            engine.addAndOrConstraint(AndOrConstraint("andor-${engine.snapshot.andOrConstraints.size + 1}", min, max, arguments.map { it.toAtom() }))
            Atom("andor", listOf(Term.Constant(min.toString()), Term.Constant(max.toString())))
        }
        is SnepsLogWff.Threshold -> Atom("thresh", listOf(Term.Constant(min.toString()), Term.Constant(max?.toString() ?: "*")) + arguments.map { Term.Compound(it.toAtom().predicate, it.toAtom().arguments) })
        is SnepsLogWff.Universal -> Atom("forall", listOf(Term.Compound("vars", variables.map { Term.Variable(it) }), Term.Compound(body.toAtom().predicate, body.toAtom().arguments)))
        is SnepsLogWff.NumericalExists -> Atom("nexists", variables.map { Term.Variable(it) } + body.map { Term.Compound(it.toAtom().predicate, it.toAtom().arguments) })
    }

    private fun translateAtomic(wff: SnepsLogWff.Atomic): Atom {
        val args = wff.arguments.map { argument ->
            when (argument) {
                is SnepsLogWff.Variable -> Term.Variable(argument.name)
                is SnepsLogWff.Atomic -> if (argument.arguments.isEmpty()) Term.Constant(argument.functor) else Term.Compound(argument.functor, argument.arguments.map { it.toAtomTerm() })
                else -> argument.toAtomTerm()
            }
        }
        return when (mode) {
            SnepsLogMode.Mode1 -> Atom(wff.functor, args)
            SnepsLogMode.Mode2 -> Atom("rel-${wff.functor}", listOf(Term.Constant(wff.functor)) + args)
            SnepsLogMode.Mode3 -> Atom(wff.functor, args)
        }
    }

    private fun SnepsLogWff.toAtomTerm(): Term = when (this) {
        is SnepsLogWff.Atomic -> if (arguments.isEmpty()) Term.Constant(functor) else Term.Compound(functor, arguments.map { it.toAtomTerm() })
        is SnepsLogWff.Variable -> Term.Variable(name)
        else -> Term.Compound(toAtom().predicate, toAtom().arguments)
    }
}
