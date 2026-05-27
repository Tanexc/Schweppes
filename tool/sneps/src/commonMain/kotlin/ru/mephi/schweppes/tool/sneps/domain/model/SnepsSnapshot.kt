package ru.mephi.schweppes.tool.sneps.domain.model

import kotlinx.serialization.Serializable

@Serializable
data class SnepsSnapshot(
    val nodes: List<SemanticNode>,
    val relations: List<RelationDefinition>,
    val contexts: List<NetworkContext>,
    val facts: List<Atom>,
    val derivedFacts: List<Atom>,
    val rules: List<Rule>,
    val andOrConstraints: List<AndOrConstraint>,
    val concepts: List<Concept>,
    val individuals: List<Individual>,
    val conceptIsa: List<InheritanceEdge>,
    val frames: List<FrameType>,
    val frameIsa: List<InheritanceEdge>,
    val frameInstances: List<FrameInstance>,
    val pathRules: Map<String, String>,
    val plans: List<PlanDefinition>,
    val goalPlans: List<GoalPlanDefinition>
)

@Serializable
data class InheritanceEdge(val child: String, val parent: String)

@Serializable
data class ScriptExecutionResult(
    val outputs: List<String>,
    val errors: List<ScriptExecutionError> = emptyList(),
    val snapshot: SnepsSnapshot? = null
)

@Serializable
data class ScriptExecutionError(
    val lineNumber: Int,
    val input: String,
    val message: String
)
