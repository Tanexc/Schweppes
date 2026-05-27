package ru.mephi.schweppes.tool.sneps.domain.model

import kotlinx.serialization.Serializable

@Serializable
data class Intensional(
    val definition: String,
    val essentialFeatures: Set<String> = emptySet(),
    val gloss: String = definition
)

@Serializable
data class Concept(
    val name: ConceptName,
    val intensional: Intensional,
    val metadata: Map<String, String> = emptyMap()
)

@Serializable
data class Individual(
    val name: IndividualName,
    val label: String = name.value,
    val metadata: Map<String, String> = emptyMap()
)
