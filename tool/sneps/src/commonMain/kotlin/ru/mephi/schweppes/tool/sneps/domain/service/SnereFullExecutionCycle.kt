package ru.mephi.schweppes.tool.sneps.domain.service

import ru.mephi.schweppes.tool.sneps.domain.model.*

class SnereFullExecutionCycle(
    private val ask: (Atom) -> Boolean,
    private val believe: (Atom) -> Unit,
    private val disbelieve: (Atom) -> Unit,
    private val primitive: MutableMap<String, (List<Term>) -> PrimitiveActionResult> = linkedMapOf()
) {
    private val plans = mutableListOf<SnerePlan>()
    private val goalPlans = mutableListOf<SnereGoalPlan>()
    private val preconditions = mutableListOf<SnerePrecondition>()
    private val effects = mutableListOf<SnereEffect>()

    fun attachPrimitive(name: String, action: (List<Term>) -> PrimitiveActionResult) {
        primitive[name] = action
    }

    fun addPlan(plan: SnerePlan) { plans += plan }
    fun addGoalPlan(plan: SnereGoalPlan) { goalPlans += plan }
    fun addPrecondition(precondition: SnerePrecondition) { preconditions += precondition }
    fun addEffect(effect: SnereEffect) { effects += effect }

    fun perform(act: Atom, depth: Int = 0): SnereExecutionResult {
        val trace = mutableListOf<SnereExecutionTrace>()
        if (depth > 32) return SnereExecutionResult(false, emptyList(), emptyList(), listOf(SnereExecutionTrace("cutoff", "Execution depth cutoff", act)))
        trace += SnereExecutionTrace("start", "About to perform ${act.render()}", act)

        val unsatisfied = preconditions.filter { matches(it.act, act) }.map { it.condition }.filterNot(ask)
        if (unsatisfied.isNotEmpty()) {
            trace += SnereExecutionTrace("precondition", "Unsatisfied preconditions: ${unsatisfied.joinToString { it.render() }}", act)
            val achieved = unsatisfied.flatMap { goal -> perform(Atom("achieve", listOf(Term.Compound(goal.predicate, goal.arguments))), depth + 1).trace }
            trace += achieved
            if (unsatisfied.any { !ask(it) }) return SnereExecutionResult(false, emptyList(), emptyList(), trace)
        }

        val primitiveAction = primitive[act.predicate]
        val primitiveResult = primitiveAction?.invoke(act.arguments)
        val planResult = if (primitiveResult == null) executePlan(act, depth, trace) else null
        val output = primitiveResult?.output ?: planResult?.output.orEmpty()
        val success = primitiveResult?.success ?: (planResult?.success ?: false)

        val assertedEffects = mutableListOf<Atom>()
        if (success) {
            effects.filter { matches(it.act, act) }.forEach { effect ->
                believe(effect.effect)
                assertedEffects += effect.effect
                trace += SnereExecutionTrace("effect", "Believed effect ${effect.effect.render()}", act, effect.effect)
            }
        }
        trace += SnereExecutionTrace("finish", "Finished ${act.render()} success=$success", act)
        return SnereExecutionResult(success, output, assertedEffects, trace)
    }

    private fun executePlan(act: Atom, depth: Int, trace: MutableList<SnereExecutionTrace>): SnereExecutionResult? {
        if (act.predicate == "achieve") {
            val goal = (act.arguments.firstOrNull() as? Term.Compound)?.let { Atom(it.functor, it.arguments) } ?: return null
            val goalPlan = goalPlans.filter { matches(it.goal, goal) }.maxByOrNull { it.priority }
            if (goalPlan != null) {
                trace += SnereExecutionTrace("goal-plan", "Selected plan ${goalPlan.plan.render()} for goal ${goal.render()}", act, goal)
                return perform(goalPlan.plan, depth + 1)
            }
        }
        val plan = plans.filter { matches(it.act, act) }.maxByOrNull { it.priority }
        return if (plan != null) {
            trace += SnereExecutionTrace("plan", "Selected plan ${plan.plan.render()} for act ${act.render()}", act)
            perform(plan.plan, depth + 1)
        } else null
    }

    fun installBuiltIns() {
        attachPrimitive("say") { args -> PrimitiveActionResult(output = listOf(args.joinToString(" ") { it.render() })) }
        attachPrimitive("believe") { args ->
            val atom = args.firstOrNull()?.asAtom()
            if (atom != null) believe(atom)
            PrimitiveActionResult(success = atom != null, asserted = listOfNotNull(atom))
        }
        attachPrimitive("disbelieve") { args ->
            val atom = args.firstOrNull()?.asAtom()
            if (atom != null) disbelieve(atom)
            PrimitiveActionResult(success = atom != null)
        }
        attachPrimitive("snsequence") { args ->
            val results = args.mapNotNull { it.asAtom() }.map { perform(it) }
            PrimitiveActionResult(results.flatMap { it.output }, results.flatMap { it.assertedEffects }, results.all { it.success })
        }
        attachPrimitive("do-all") { args ->
            val results = args.mapNotNull { it.asAtom() }.map { perform(it) }
            PrimitiveActionResult(results.flatMap { it.output }, results.flatMap { it.assertedEffects }, results.all { it.success })
        }
        attachPrimitive("do-one") { args -> args.mapNotNull { it.asAtom() }.firstOrNull()?.let { perform(it).toPrimitiveResult() } ?: PrimitiveActionResult(success = false) }
        attachPrimitive("snif") { args -> args.mapNotNull { it.asAtom() }.firstOrNull { ask(it) }?.let { perform(it).toPrimitiveResult() } ?: PrimitiveActionResult(success = false) }
        attachPrimitive("withall") { args -> PrimitiveActionResult(output = listOf("withall placeholder executed over ${args.size} argument(s)")) }
        attachPrimitive("withsome") { args -> PrimitiveActionResult(output = listOf("withsome placeholder executed over ${args.size} argument(s)")) }
    }

    private fun matches(pattern: Atom, value: Atom): Boolean = Unifier.unify(pattern, value) != null

    private fun Term.asAtom(): Atom? = when (this) {
        is Term.Compound -> Atom(functor, arguments)
        else -> null
    }

    private fun SnereExecutionResult.toPrimitiveResult(): PrimitiveActionResult = PrimitiveActionResult(output, assertedEffects, success)
}
