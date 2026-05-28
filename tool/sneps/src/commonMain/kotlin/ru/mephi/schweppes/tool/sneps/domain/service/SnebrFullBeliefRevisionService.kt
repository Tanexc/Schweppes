package ru.mephi.schweppes.tool.sneps.domain.service

import ru.mephi.schweppes.tool.sneps.domain.model.*

class SnebrFullBeliefRevisionService(private val engine: SnepsEngine) {
    
    fun buildSupportSets(): List<SupportSet> {
        val result = mutableListOf<SupportSet>()
        val snapshot = engine.snapshot
        
        // Build support sets for asserted facts
        snapshot.facts.forEachIndexed { index, atom ->
            val supportingNodes = findSupportingNodes(atom)
            result += SupportSet("support-hyp-${index + 1}", atom, supportingNodes)
        }
        
        // Build support sets for derived facts
        snapshot.derivedFacts.forEachIndexed { index, atom ->
            val supportingNodes = findSupportingNodes(atom)
            result += SupportSet("support-der-${index + 1}", atom, supportingNodes)
        }
        
        return result
    }
    
    private fun findSupportingNodes(atom: Atom): Set<NodeId> {
        // Find nodes that support this atom through direct assertion or derivation
        val supportingNodes = mutableSetOf<NodeId>()
        
        // Check if atom is directly asserted
        if (atom in engine.snapshot.facts) {
            // Find the molecular node representing this atom
            engine.snapshot.nodes.forEach { node ->
                if (node.asserted && representsAtom(node, atom)) {
                    supportingNodes.add(node.id)
                }
            }
        }
        
        // Check if atom is derived from rules
        engine.snapshot.rules.forEach { rule ->
            if (rule.consequents.any { consequent ->
                Unifier.unify(consequent, atom) != null
            }) {
                // This rule can derive the atom, so its antecedents support it
                rule.antecedents.forEach { antecedent ->
                    findSupportingNodes(antecedent).forEach { supportingNodes.add(it) }
                }
            }
        }
        
        return supportingNodes
    }
    
    private fun representsAtom(node: SemanticNode, atom: Atom): Boolean {
        // Check if this molecular node represents the given atom
        // This is a simplified check - in a real implementation, you'd need to match the structure
        return node.outgoing.any { (relation, targets) ->
            relation.value == atom.predicate && targets.size == atom.arguments.size
        }
    }

    fun detectContradictions(context: ContextName): List<Contradiction> {
        val snapshot = engine.snapshot
        val asserted = snapshot.facts
        val derived = snapshot.derivedFacts
        val all = asserted + derived
        
        return all.flatMap { atom ->
            val opposite = atom.copy(positive = !atom.positive)
            if (opposite in all && atom.positive) listOf(
                Contradiction(
                    id = "contradiction-${atom.render().hashCode().toString().replace('-', 'n')}",
                    positive = atom,
                    negative = opposite,
                    positiveSupport = null, // Will be populated by buildSupportSets
                    negativeSupport = null, // Will be populated by buildSupportSets
                    context = context
                )
            ) else emptyList()
        }.distinctBy { it.id }
    }

    fun computeCulpritCandidates(contradiction: Contradiction, existingRestrictions: Set<Set<NodeId>>): List<CulpritCandidate> {
        val supportSets = buildSupportSets()
        val supportsByConclusion = supportSets.associateBy { it.conclusion }
        
        // Update contradiction with actual support sets
        val updatedContradiction = contradiction.copy(
            positiveSupport = supportsByConclusion[contradiction.positive],
            negativeSupport = supportsByConclusion[contradiction.negative]
        )
        
        return culpritCandidates(updatedContradiction, existingRestrictions)
    }

    fun removeCulprit(culprit: NodeId, context: ContextName) {
        // Remove the culprit node from the context
        engine.removeFromContext(context, setOf(culprit))
    }

    fun revise(
        context: ContextName,
        strategy: CulpritStrategy = CulpritStrategy.HighestDegree
    ): BeliefRevisionResult {
        val snapshot = engine.snapshot
        val supportSets = buildSupportSets()
        val contradictions = detectContradictions(context)
        val supportsByConclusion = supportSets.associateBy { it.conclusion }
        
        // Update contradictions with actual support sets
        val updatedContradictions = contradictions.map { contradiction ->
            contradiction.copy(
                positiveSupport = supportsByConclusion[contradiction.positive],
                negativeSupport = supportsByConclusion[contradiction.negative]
            )
        }

        val decisions = updatedContradictions.map { contradiction ->
            val candidates = culpritCandidates(contradiction, emptySet()) // No existing restrictions for now
            val selected = choose(candidates, strategy)
            val action = selected?.let { BeliefRevisionAction.RemoveHypothesis(it.hypothesis) }
                ?: BeliefRevisionAction.KeepAndWarn
            BeliefRevisionDecision(contradiction, candidates, selected, action)
        }
        
        val restrictions = updatedContradictions.mapIndexed { index, contradiction ->
            RestrictionSet(
                id = "restriction-${index + 1}",
                forbiddenHypotheses = (contradiction.positiveSupport?.hypotheses.orEmpty() + contradiction.negativeSupport?.hypotheses.orEmpty()).toSet(),
                reason = "Contradiction between ${contradiction.positive.render()} and ${contradiction.negative.render()}"
            )
        }
        
        return BeliefRevisionResult(updatedContradictions, decisions, restrictions)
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
