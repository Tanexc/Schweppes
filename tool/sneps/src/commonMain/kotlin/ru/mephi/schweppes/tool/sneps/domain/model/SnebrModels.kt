package ru.mephi.schweppes.tool.sneps.domain.model

import kotlinx.serialization.Serializable

@Serializable
data class SupportSet(
    val id: String,
    val conclusion: Atom,
    val hypotheses: Set<NodeId>,
    val derivedFrom: Set<String> = emptySet()
)

@Serializable
data class Contradiction(
    val id: String,
    val positive: Atom,
    val negative: Atom,
    val positiveSupport: SupportSet?,
    val negativeSupport: SupportSet?,
    val context: ContextName = SnepsDefaults.DefaultContext
)

@Serializable
data class RestrictionSet(
    val id: String,
    val forbiddenHypotheses: Set<NodeId>,
    val reason: String
)

@Serializable
data class CulpritCandidate(
    val hypothesis: NodeId,
    val score: Int,
    val reasons: List<String>
)

@Serializable
data class BeliefRevisionDecision(
    val contradiction: Contradiction,
    val candidates: List<CulpritCandidate>,
    val selected: CulpritCandidate?,
    val action: BeliefRevisionAction
)

@Serializable
sealed interface BeliefRevisionAction {
    @Serializable
    data class RemoveHypothesis(val node: NodeId) : BeliefRevisionAction

    @Serializable
    data class AddRestriction(val restriction: RestrictionSet) : BeliefRevisionAction

    @Serializable
    data object KeepAndWarn : BeliefRevisionAction
}

@Serializable
data class BeliefRevisionResult(
    val contradictions: List<Contradiction>,
    val decisions: List<BeliefRevisionDecision>,
    val restrictions: List<RestrictionSet>
)
