package ru.mephi.schweppes.tool.sneps.domain.service

import ru.mephi.schweppes.tool.sneps.domain.model.*

class SnebrFullBeliefRevisionService {
    fun buildSupportSets(asserted: Set<Atom>, derived: Set<Atom>, nodeIndex: Map<Atom, NodeId>): List<SupportSet> {
        val result = mutableListOf<SupportSet>()
        asserted.forEachIndexed { index, atom ->
            result += SupportSet("support-hyp-${index + 1}", atom, listOfNotNull(nodeIndex[atom]).toSet())
        }
        derived.forEachIndexed { index, atom ->
            val hypotheses = asserted.filter { samePredicateFamily(it, atom) }.mapNotNullTo(linkedSetOf()) { nodeIndex[it] }
            result += SupportSet("support-der-${index + 1}", atom, hypotheses)
        }
        return result
    }

    fun revise(
        context: NetworkContext,
        asserted: Set<Atom>,
        derived: Set<Atom>,
        supportSets: List<SupportSet>,
        strategy: CulpritStrategy = CulpritStrategy.HighestDegree
    ): BeliefRevisionResult {
        val supportsByConclusion = supportSets.associateBy { it.conclusion }
        val all = asserted + derived
        val contradictions = all.flatMap { atom ->
            val opposite = atom.copy(positive = !atom.positive)
            if (opposite in all && atom.positive) listOf(
                Contradiction(
                    id = "contradiction-${atom.render().hashCode().toString().replace('-', 'n')}",
                    positive = atom,
                    negative = opposite,
                    positiveSupport = supportsByConclusion[atom],
                    negativeSupport = supportsByConclusion[opposite],
                    context = context.name
                )
            ) else emptyList()
        }.distinctBy { it.id }

        val decisions = contradictions.map { contradiction ->
            val candidates = culpritCandidates(contradiction, context.restrictions)
            val selected = choose(candidates, strategy)
            val action = selected?.let { BeliefRevisionAction.RemoveHypothesis(it.hypothesis) }
                ?: BeliefRevisionAction.KeepAndWarn
            BeliefRevisionDecision(contradiction, candidates, selected, action)
        }
        val restrictions = contradictions.mapIndexed { index, contradiction ->
            RestrictionSet(
                id = "restriction-${index + 1}",
                forbiddenHypotheses = (contradiction.positiveSupport?.hypotheses.orEmpty() + contradiction.negativeSupport?.hypotheses.orEmpty()).toSet(),
                reason = "Contradiction between ${contradiction.positive.render()} and ${contradiction.negative.render()}"
            )
        }
        return BeliefRevisionResult(contradictions, decisions, restrictions)
    }

    private fun culpritCandidates(contradiction: Contradiction, existingRestrictions: Set<Set<NodeId>>): List<CulpritCandidate> {
        val hypotheses = contradiction.positiveSupport?.hypotheses.orEmpty() + contradiction.negativeSupport?.hypotheses.orEmpty()
        return hypotheses.distinct().map { hypothesis ->
            val restrictionHits = existingRestrictions.count { hypothesis in it }
            CulpritCandidate(
                hypothesis = hypothesis,
                score = 10 + restrictionHits,
                reasons = listOf("Participates in contradictory support set", "Existing restriction hits: $restrictionHits")
            )
        }.sortedByDescending { it.score }
    }

    private fun choose(candidates: List<CulpritCandidate>, strategy: CulpritStrategy): CulpritCandidate? = when (strategy) {
        CulpritStrategy.HighestDegree -> candidates.maxByOrNull { it.score }
        CulpritStrategy.FirstHypothesis -> candidates.firstOrNull()
        CulpritStrategy.Manual -> null
    }

    private fun samePredicateFamily(left: Atom, right: Atom): Boolean = left.predicate == right.predicate || left.arguments.any { it in right.arguments }
}

enum class CulpritStrategy {
    HighestDegree,
    FirstHypothesis,
    Manual
}
