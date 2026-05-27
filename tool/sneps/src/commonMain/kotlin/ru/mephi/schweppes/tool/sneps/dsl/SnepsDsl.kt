package ru.mephi.schweppes.tool.sneps.dsl

import ru.mephi.schweppes.tool.sneps.application.service.SnepsEngine
import ru.mephi.schweppes.tool.sneps.domain.model.*

fun snepsKnowledgeBase(block: SnepsDsl.() -> Unit): SnepsEngine = SnepsEngine().also { engine -> SnepsDsl(engine).block() }

class SnepsDsl internal constructor(private val engine: SnepsEngine) {
    fun concepts(block: ConceptDsl.() -> Unit) = ConceptDsl(engine).block()
    fun individuals(block: IndividualDsl.() -> Unit) = IndividualDsl(engine).block()
    fun frames(block: FrameDsl.() -> Unit) = FrameDsl(engine).block()
    fun rules(block: RuleDsl.() -> Unit) = RuleDsl(engine).block()
    fun script(text: String) = SnepsScriptDsl(engine).run(text)
}

class ConceptDsl internal constructor(private val engine: SnepsEngine) {
    fun concept(name: String, definition: String, vararg features: String) = engine.registerConcept(name, definition, features.toSet())
    infix fun String.isa(parent: String) = engine.addConceptIsa(this, parent)
}

class IndividualDsl internal constructor(private val engine: SnepsEngine) {
    fun individual(name: String, concept: String) = engine.assertInstance(name, concept)
}

class FrameDsl internal constructor(private val engine: SnepsEngine) {
    fun frame(name: String, definition: String, block: FrameBuilder.() -> Unit) {
        val builder = FrameBuilder()
        builder.block()
        engine.defineFrame(name, definition, builder.slots)
    }

    infix fun String.isa(parent: String) = engine.addFrameIsa(this, parent)

    fun relation(name: String, frame: String, vararg args: Pair<String, String>) {
        engine.assertFrameInstance(name, frame, args.groupBy({ it.first }, { it.second }).mapValues { it.value.toSet() })
    }
}

class FrameBuilder {
    internal val slots: MutableList<FrameSlot> = mutableListOf()
    fun slot(name: String, concept: String, required: Boolean = true, many: Boolean = false, description: String = "") {
        slots += FrameSlot(name, ConceptName(concept), required, many, description)
    }
}

class RuleDsl internal constructor(private val engine: SnepsEngine) {
    fun rule(name: String, antecedents: List<Atom>, consequents: List<Atom>) = engine.addRule(Rule(name, antecedents, consequents))
}

class SnepsScriptDsl internal constructor(private val engine: SnepsEngine) {
    fun run(text: String) = ru.mephi.schweppes.tool.sneps.application.service.SnepsScriptRunner(engine).run(text)
}
