package ru.mephi.schweppes.tool.sneps.application.service

import ru.mephi.schweppes.tool.sneps.domain.model.*
import ru.mephi.schweppes.tool.sneps.application.mapper.UiGraphMapper
import ru.mephi.schweppes.tool.sneps.dto.CanvasGraphDto
import ru.mephi.schweppes.tool.sneps.dto.DemoReplayDto
import ru.mephi.schweppes.tool.sneps.infrastructure.adapter.SnepsNetSerializer

interface SnepsBackendService {
    fun reset(resetRelations: Boolean = true)
    fun loadLmsDemo(): SnepsSnapshot
    fun runScript(script: String): ScriptExecutionResult
    fun defineRelation(name: String, description: String = "")
    fun assertInstance(individual: String, concept: String)
    fun isInstanceOf(individual: String, concept: String): Boolean
    fun extensionOf(concept: String): Set<String>
    fun defineFrame(name: String, definition: String, slots: List<FrameSlot>)
    fun assertFrameInstance(name: String, frame: String, arguments: Map<String, Set<String>>)
    fun isFrameInstanceOf(instance: String, frame: String): Boolean
    fun deduce(atom: Atom): List<Atom>
    fun perform(action: Atom): PrimitiveActionResult
    fun snapshot(): SnepsSnapshot
    fun graph(): KnowledgeGraph
    fun graphDot(): String
    fun runSnepsLog(script: String): List<SnepsLogExecutionResult>
    fun replayDemo(script: String): DemoReplayDto
    fun canvasGraph(): CanvasGraphDto
    fun exportJsonSnapshot(): String
    fun exportOutNet(): String
}

class DefaultSnepsBackendService(
    private val engine: SnepsEngine = SnepsEngine()
) : SnepsBackendService {
    override fun reset(resetRelations: Boolean) = engine.reset(resetRelations)

    override fun loadLmsDemo(): SnepsSnapshot {
        LmsKnowledgeBaseFactory.fill(engine)
        return engine.snapshot
    }

    override fun runScript(script: String): ScriptExecutionResult = SnepsScriptRunner(engine).run(script)

    override fun defineRelation(name: String, description: String) = engine.defineRelation(name, description)

    override fun assertInstance(individual: String, concept: String) = engine.assertInstance(individual, concept)

    override fun isInstanceOf(individual: String, concept: String): Boolean = engine.isInstanceOf(individual, concept)

    override fun extensionOf(concept: String): Set<String> = engine.extensionOf(concept).mapTo(linkedSetOf()) { it.value }

    override fun defineFrame(name: String, definition: String, slots: List<FrameSlot>) = engine.defineFrame(name, definition, slots)

    override fun assertFrameInstance(name: String, frame: String, arguments: Map<String, Set<String>>) = engine.assertFrameInstance(name, frame, arguments)

    override fun isFrameInstanceOf(instance: String, frame: String): Boolean = engine.isFrameInstanceOf(instance, frame)

    override fun deduce(atom: Atom): List<Atom> = engine.deduce(atom)

    override fun perform(action: Atom): PrimitiveActionResult = engine.perform(action)

    override fun snapshot(): SnepsSnapshot = engine.snapshot

    override fun graph(): KnowledgeGraph = engine.exportGraph()

    override fun graphDot(): String = engine.exportGraph().toDot()

    override fun runSnepsLog(script: String): List<SnepsLogExecutionResult> = SnepsLogRunner(engine).run(script)

    override fun replayDemo(script: String): DemoReplayDto = DemoReplayService(SnepsScriptRunner(engine)).replay(script)

    override fun canvasGraph(): CanvasGraphDto = UiGraphMapper().toCanvas(engine.exportGraph())

    override fun exportJsonSnapshot(): String = SnepsNetSerializer().exportJson(engine.snapshot)

    override fun exportOutNet(): String = SnepsNetSerializer().exportOutNet(engine.snapshot)
}

object LmsKnowledgeBaseFactory {
    fun create(): SnepsEngine = SnepsEngine().also { fill(it) }

    fun fill(engine: SnepsEngine) {
        engine.reset(resetRelations = true)
        engine.registerConcept("Лицо", "человек, участвующий в учебном процессе", setOf("имеет идентичность в предметной области"))
        engine.registerConcept("Пользователь", "зарегистрированное лицо, имеющее учетную запись LMS", setOf("имеет логин", "может выполнять действия в системе"))
        engine.registerConcept("Студент", "пользователь, проходящий обучение", setOf("может быть записан на курс", "может отправлять ответы"))
        engine.registerConcept("Преподаватель", "пользователь, ведущий учебные курсы", setOf("может вести курс", "может публиковать лекции"))
        engine.registerConcept("УчебнаяСущность", "объект учебного процесса", setOf("используется в обучении"))
        engine.registerConcept("Курс", "учебная сущность, объединяющая участников и материалы", setOf("имеет преподавателя", "может содержать лекции"))
        engine.registerConcept("Лекция", "структурный учебный модуль курса", setOf("относится к курсу"))

        engine.addConceptIsa("Пользователь", "Лицо")
        engine.addConceptIsa("Студент", "Пользователь")
        engine.addConceptIsa("Преподаватель", "Пользователь")
        engine.addConceptIsa("Курс", "УчебнаяСущность")
        engine.addConceptIsa("Лекция", "УчебнаяСущность")

        engine.assertInstance("Анна", "Студент")
        engine.assertInstance("Григорий", "Студент")
        engine.assertInstance("Петров", "Преподаватель")
        engine.assertInstance("KotlinBackend", "Курс")
        engine.assertInstance("Лекция1", "Лекция")

        engine.defineFrame(
            name = "УчастиеВКурсе",
            definition = "пользователь участвует в учебном курсе",
            slots = listOf(FrameSlot("участник", ConceptName("Пользователь")), FrameSlot("курс", ConceptName("Курс")))
        )
        engine.defineFrame(
            name = "ЗаписанНаКурс",
            definition = "студент записан на курс",
            slots = listOf(FrameSlot("участник", ConceptName("Студент")), FrameSlot("курс", ConceptName("Курс")))
        )
        engine.defineFrame(
            name = "ВедетКурс",
            definition = "преподаватель ведет курс",
            slots = listOf(FrameSlot("участник", ConceptName("Преподаватель")), FrameSlot("курс", ConceptName("Курс")))
        )
        engine.defineFrame(
            name = "СодержитЛекцию",
            definition = "курс содержит лекцию",
            slots = listOf(FrameSlot("курс", ConceptName("Курс")), FrameSlot("лекция", ConceptName("Лекция")))
        )

        engine.addFrameIsa("ЗаписанНаКурс", "УчастиеВКурсе")
        engine.addFrameIsa("ВедетКурс", "УчастиеВКурсе")

        engine.assertFrameInstance("r1", "ВедетКурс", mapOf("участник" to setOf("Петров"), "курс" to setOf("KotlinBackend")))
        engine.assertFrameInstance("r2", "ЗаписанНаКурс", mapOf("участник" to setOf("Анна"), "курс" to setOf("KotlinBackend")))
        engine.assertFrameInstance("r3", "ЗаписанНаКурс", mapOf("участник" to setOf("Григорий"), "курс" to setOf("KotlinBackend")))
        engine.assertFrameInstance("r4", "СодержитЛекцию", mapOf("курс" to setOf("KotlinBackend"), "лекция" to setOf("Лекция1")))

        engine.addRule(
            Rule(
                name = "instance-of follows ISA",
                antecedents = listOf(Atom("instance-of", listOf(Term.Variable("x"), Term.Variable("c1"))), Atom("ISA", listOf(Term.Variable("c1"), Term.Variable("c2")))),
                consequents = listOf(Atom("instance-of", listOf(Term.Variable("x"), Term.Variable("c2"))))
            )
        )
        engine.addRule(
            Rule(
                name = "ISA is transitive",
                antecedents = listOf(Atom("ISA", listOf(Term.Variable("c1"), Term.Variable("c2"))), Atom("ISA", listOf(Term.Variable("c2"), Term.Variable("c3")))),
                consequents = listOf(Atom("ISA", listOf(Term.Variable("c1"), Term.Variable("c3"))))
            )
        )
        engine.addRule(
            Rule(
                name = "frame instance follows frame ISA",
                antecedents = listOf(Atom("frame-instance-of", listOf(Term.Variable("x"), Term.Variable("f1"))), Atom("frame-ISA", listOf(Term.Variable("f1"), Term.Variable("f2")))),
                consequents = listOf(Atom("frame-instance-of", listOf(Term.Variable("x"), Term.Variable("f2"))))
            )
        )
    }
}
