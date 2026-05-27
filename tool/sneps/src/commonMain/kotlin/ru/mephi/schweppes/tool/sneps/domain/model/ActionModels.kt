package ru.mephi.schweppes.tool.sneps.domain.model

import kotlinx.serialization.Serializable

@Serializable
data class PrimitiveActionResult(
    val output: List<String> = emptyList(),
    val asserted: List<Atom> = emptyList(),
    val success: Boolean = true
)

@Serializable
data class PlanDefinition(
    val act: Atom,
    val plan: Atom
)

@Serializable
data class GoalPlanDefinition(
    val goal: Atom,
    val plan: Atom
)
