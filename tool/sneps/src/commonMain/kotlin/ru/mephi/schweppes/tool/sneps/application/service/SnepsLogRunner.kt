package ru.mephi.schweppes.tool.sneps.application.service

import ru.mephi.schweppes.tool.sneps.domain.model.*

class SnepsLogRunner(private val engine: SnepsEngine) {
    private var mode: SnepsLogMode = SnepsLogMode.Mode1

    fun run(source: String): List<SnepsLogExecutionResult> = SnepsLogParser(source).parseCommands().map { command ->
        val output = execute(command)
        SnepsLogExecutionResult(command, output, engine.snapshot)
    }

    fun execute(command: SnepsLogCommand): List<String> = when (command) {
        is SnepsLogCommand.AssertWff -> {
            val translated = translate(command.wff)
            if (translated.isEmpty()) listOf("No assertable form: ${command.wff}")
            else {
                translated.forEach(engine::assertFact)
                if (command.activate) translated.flatMap { engine.deduce(it) }.map { it.render() } else translated.map { "asserted ${it.render()}" }
            }
        }
        is SnepsLogCommand.Ask -> translate(command.wff).flatMap { engine.deduce(it, command.positiveLimit) }.map { it.render() }
        is SnepsLogCommand.AskIfNot -> translate(command.wff).map { it.copy(positive = false) }.flatMap { engine.deduce(it) }.map { it.render() }
        is SnepsLogCommand.AskWh -> translate(command.wff).flatMap { if (command.askNot) engine.askWh(it.copy(positive = false)) else engine.askWh(it) }.map { substitution ->
            substitution.bindings.entries.joinToString(prefix = "{", postfix = "}") { (key, value) -> "$key=${value.render()}" }
        }
        is SnepsLogCommand.DefineFrame -> {
            if (engine.snapshot.concepts.none { it.name.value == "Thing" }) engine.registerConcept("Thing", "generic SNePSLOG term")
            val slots = command.relations.drop(1).map { FrameSlot(it, ConceptName("Thing"), required = false, many = true) }
            engine.defineFrame(command.name, "SNePSLOG Mode ${mode.name} frame ${command.name}", slots, command.gloss ?: command.name)
            listOf("defined frame ${command.name}")
        }
        is SnepsLogCommand.DefinePath -> {
            engine.definePath(command.relation, command.path)
            listOf("defined path ${command.relation}")
        }
        is SnepsLogCommand.SetMode -> {
            mode = command.mode
            engine.reset(resetRelations = !command.preserveRelations)
            listOf("SNePSLOG mode set to ${mode.name}")
        }
        is SnepsLogCommand.Load -> listOf("load is delegated to UI/file adapter: ${command.filePath}")
        SnepsLogCommand.ClearKb -> {
            engine.reset(resetRelations = true)
            listOf("Knowledge Base Cleared")
        }
        SnepsLogCommand.ListTerms -> engine.snapshot.facts.map { it.render() } + engine.snapshot.derivedFacts.map { it.render() }
        SnepsLogCommand.ListWffs -> engine.snapshot.facts.map { it.render() }
        SnepsLogCommand.ListContexts -> engine.snapshot.contexts.map { it.name.value }
        is SnepsLogCommand.Show -> listOf(engine.exportGraph().toDot())
        is SnepsLogCommand.Perform -> translate(command.act).flatMap { engine.perform(it).output }
        is SnepsLogCommand.RawSnepsUl -> SnepsScriptRunner(engine).run("(${command.source})").outputs
    }

    private fun translate(wff: SnepsLogWff): List<Atom> = when (wff) {
        is SnepsLogWff.Atomic -> listOf(Atom(wff.functor, wff.arguments.map(::termOf)))
        is SnepsLogWff.Variable -> listOf(Atom(wff.name, emptyList()))
        is SnepsLogWff.Negated -> translate(wff.value).map { it.copy(positive = false) }
        is SnepsLogWff.Infix -> wff.terms.flatMap(::translate)
        is SnepsLogWff.Entailment -> {
            val ants = wff.antecedents.flatMap(::translate)
            val cqs = wff.consequents.flatMap(::translate)
            engine.addRule(Rule("snepslog-rule-${engine.snapshot.rules.size + 1}", ants, cqs, when (wff.kind) {
                SnepsLogEntailmentKind.AndEntailment -> RuleKind.AndEntailment
                SnepsLogEntailmentKind.OrEntailment -> RuleKind.OrEntailment
                SnepsLogEntailmentKind.BiConditional -> RuleKind.AndEntailment
                SnepsLogEntailmentKind.NumericalEntailment -> RuleKind.NumericalEntailment
            }))
            emptyList()
        }
        is SnepsLogWff.AndOr -> {
            engine.addAndOrConstraint(AndOrConstraint("snepslog-andor-${engine.snapshot.andOrConstraints.size + 1}", wff.min, wff.max, wff.arguments.flatMap(::translate)))
            emptyList()
        }
        is SnepsLogWff.Threshold -> {
            engine.addAndOrConstraint(AndOrConstraint("snepslog-thresh-${engine.snapshot.andOrConstraints.size + 1}", wff.min, wff.max ?: Int.MAX_VALUE, wff.arguments.flatMap(::translate)))
            emptyList()
        }
        is SnepsLogWff.Universal -> translate(wff.body)
        is SnepsLogWff.NumericalExists -> wff.body.flatMap(::translate)
    }

    private fun termOf(wff: SnepsLogWff): Term = when (wff) {
        is SnepsLogWff.Atomic -> if (wff.arguments.isEmpty()) Term.Constant(wff.functor) else Term.Compound(wff.functor, wff.arguments.map(::termOf))
        is SnepsLogWff.Variable -> Term.Variable(wff.name)
        is SnepsLogWff.Negated -> Term.Compound("not", listOf(termOf(wff.value)))
        is SnepsLogWff.Infix -> Term.Compound(wff.operator.name, wff.terms.map(::termOf))
        is SnepsLogWff.Entailment -> Term.Compound(wff.kind.name, (wff.antecedents + wff.consequents).map(::termOf))
        is SnepsLogWff.AndOr -> Term.Compound("andor", wff.arguments.map(::termOf))
        is SnepsLogWff.Threshold -> Term.Compound("thresh", wff.arguments.map(::termOf))
        is SnepsLogWff.Universal -> Term.Compound("all", listOf(Term.Compound("vars", wff.variables.map { Term.Constant(it) }), termOf(wff.body)))
        is SnepsLogWff.NumericalExists -> Term.Compound("nexists", wff.body.map(::termOf))
    }
}
