package ru.mephi.schweppes.tool.sneps.domain.service

import ru.mephi.schweppes.tool.sneps.domain.model.*

class SnereExecutionEngine(
    private val deduce: (Atom) -> List<Atom>,
    private val assertFact: (Atom) -> Unit,
    private val primitiveActions: Map<String, (List<Term>) -> PrimitiveActionResult>,
    private val plans: () -> List<SnerePlan>,
    private val goalPlans: () -> List<SnereGoalPlan>,
    private val preconditions: () -> List<SnerePrecondition>,
    private val effects: () -> List<SnereEffect>,
    private val maxDepth: Int = 16
) {
    fun perform(act: Atom): SnereExecutionResult = performInternal(act, 0)

    fun achieve(goal: Atom): SnereExecutionResult {
        val candidates = goalPlans().filter { Unifier.unify(it.goal, goal) != null }.sortedBy { it.priority }
        if (candidates.isEmpty()) return SnereExecutionResult(false, emptyList(), emptyList(), listOf(SnereExecutionTrace("goal", "no plan for goal ${goal.render()}", fact = goal)))
        val traces = mutableListOf(SnereExecutionTrace("goal", "achieving ${goal.render()}", fact = goal))
        val outputs = mutableListOf<String>()
        val asserted = mutableListOf<Atom>()
        for (candidate in candidates) {
            val result = performInternal(candidate.plan, 1)
            traces += result.trace
            outputs += result.output
            asserted += result.assertedEffects
            if (result.success) return SnereExecutionResult(true, outputs, asserted, traces)
        }
        return SnereExecutionResult(false, outputs, asserted, traces)
    }

    private fun performInternal(act: Atom, depth: Int): SnereExecutionResult {
        if (depth > maxDepth) return SnereExecutionResult(false, emptyList(), emptyList(), listOf(SnereExecutionTrace("cutoff", "depth cutoff", act)))
        val trace = mutableListOf(SnereExecutionTrace("start", "about to do ${act.render()}", act))
        val missingPreconditions = preconditions().filter { Unifier.unify(it.act, act) != null }.map { it.condition }.filter { deduce(it).isEmpty() }
        val output = mutableListOf<String>()
        val assertedEffects = mutableListOf<Atom>()
        if (missingPreconditions.isNotEmpty()) {
            trace += SnereExecutionTrace("precondition", "missing ${missingPreconditions.joinToString { it.render() }}", act)
            missingPreconditions.forEach { condition ->
                val achieved = achieve(condition)
                trace += achieved.trace
                output += achieved.output
                assertedEffects += achieved.assertedEffects
                if (!achieved.success) return SnereExecutionResult(false, output, assertedEffects, trace)
            }
        }
        primitiveActions[act.predicate]?.let { primitive ->
            val result = primitive(act.arguments)
            trace += SnereExecutionTrace("primitive", "primitive ${act.predicate} executed", act)
            result.asserted.forEach {
                assertFact(it)
                assertedEffects += it
            }
            effects().filter { Unifier.unify(it.act, act) != null }.forEach {
                assertFact(it.effect)
                assertedEffects += it.effect
                trace += SnereExecutionTrace("effect", "believed effect ${it.effect.render()}", act, it.effect)
            }
            return SnereExecutionResult(result.success, output + result.output, assertedEffects, trace)
        }
        val candidates = plans().filter { Unifier.unify(it.act, act) != null }.sortedBy { it.priority }
        if (candidates.isEmpty()) return SnereExecutionResult(false, output, assertedEffects, trace + SnereExecutionTrace("plan", "no plan for ${act.render()}", act))
        for (candidate in candidates) {
            trace += SnereExecutionTrace("plan", "selected plan ${candidate.id}", act)
            val result = performInternal(candidate.plan, depth + 1)
            trace += result.trace
            output += result.output
            assertedEffects += result.assertedEffects
            if (result.success) {
                effects().filter { Unifier.unify(it.act, act) != null }.forEach {
                    assertFact(it.effect)
                    assertedEffects += it.effect
                }
                return SnereExecutionResult(true, output, assertedEffects, trace)
            }
        }
        return SnereExecutionResult(false, output, assertedEffects, trace)
    }
}
