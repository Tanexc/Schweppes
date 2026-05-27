package ru.mephi.schweppes.tool.sneps.domain.model

import kotlinx.serialization.Serializable

@Serializable
data class SnereAct(
    val id: String,
    val action: Atom,
    val primitive: Boolean = false
)

@Serializable
data class SnerePlan(
    val id: String,
    val act: Atom,
    val plan: Atom,
    val priority: Int = 0
)

@Serializable
data class SnereGoalPlan(
    val id: String,
    val goal: Atom,
    val plan: Atom,
    val priority: Int = 0
)

@Serializable
data class SnerePrecondition(
    val act: Atom,
    val condition: Atom
)

@Serializable
data class SnereEffect(
    val act: Atom,
    val effect: Atom
)

@Serializable
data class SnereExecutionTrace(
    val phase: String,
    val message: String,
    val act: Atom? = null,
    val fact: Atom? = null
)

@Serializable
data class SnereExecutionResult(
    val success: Boolean,
    val output: List<String>,
    val assertedEffects: List<Atom>,
    val trace: List<SnereExecutionTrace>
)
