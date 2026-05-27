package ru.mephi.schweppes.tool.sneps.domain.service

import ru.mephi.schweppes.tool.sneps.domain.model.*

class SnebrBeliefRevisionService {
    fun detectContradictions(facts: Collection<Atom>, supportSets: Collection<SupportSet>, context: ContextName = SnepsDefaults.DefaultContext): List<Contradiction> {
        val positives = facts.filter { it.positive }.toSet()
        val negatives = facts.filter { !it.positive }.map { it.copy(positive = true) }.toSet()
        val supportsByConclusion = supportSets.associateBy { it.conclusion }
        return positives.intersect(negatives).mapIndexed { index, atom ->
            Contradiction(
                id = "contradiction-${index + 1}",
                positive = atom,
                negative = atom.copy(positive = false),
                positiveSupport = supportsByConclusion[atom],
                negativeSupport = supportsByConclusion[atom.copy(positive = false)],
                context = context
            )
        }
    }

    fun revise(
        facts: Collection<Atom>,
        supportSets: Collection<SupportSet>,
        protectedHypotheses: Set<NodeId> = emptySet(),
        context: ContextName = SnepsDefaults.DefaultContext
    ): BeliefRevisionResult {
        val contradictions = detectContradictions(facts, supportSets, context)
        val restrictions = mutableListOf<RestrictionSet>()
        val decisions = contradictions.map { contradiction ->
            val candidates = culpritCandidates(contradiction, protectedHypotheses)
            val selected = candidates.minWithOrNull(compareBy<CulpritCandidate> { it.score }.thenBy { it.hypothesis.value })
            val action = if (selected != null) BeliefRevisionAction.RemoveHypothesis(selected.hypothesis)
            else BeliefRevisionAction.AddRestriction(
                RestrictionSet(
                    id = "restriction-${restrictions.size + 1}",
                    forbiddenHypotheses = contradiction.positiveSupport?.hypotheses.orEmpty() + contradiction.negativeSupport?.hypotheses.orEmpty(),
                    reason = "Contradiction between ${contradiction.positive.render()} and ${contradiction.negative.render()}"
                ).also(restrictions::add)
            )
            BeliefRevisionDecision(contradiction, candidates, selected, action)
        }
        return BeliefRevisionResult(contradictions, decisions, restrictions)
    }

    private fun culpritCandidates(contradiction: Contradiction, protectedHypotheses: Set<NodeId>): List<CulpritCandidate> {
        val positive = contradiction.positiveSupport?.hypotheses.orEmpty()
        val negative = contradiction.negativeSupport?.hypotheses.orEmpty()
        val all = (positive + negative).filterNot { it in protectedHypotheses }
        return all.map { hypothesis ->
            val reasons = buildList {
                if (hypothesis in positive) add("supports positive side")
                if (hypothesis in negative) add("supports negative side")
                if (positive.size + negative.size > 2) add("part of larger support set")
            }
            CulpritCandidate(hypothesis, score = reasons.size, reasons = reasons)
        }.distinctBy { it.hypothesis }
    }
}
