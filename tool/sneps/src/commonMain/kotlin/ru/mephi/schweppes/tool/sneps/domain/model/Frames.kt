package ru.mephi.schweppes.tool.sneps.domain.model

import kotlinx.serialization.Serializable

@Serializable
data class FrameSlot(
    val name: String,
    val domain: ConceptName,
    val required: Boolean = true,
    val many: Boolean = false,
    val description: String = ""
)

@Serializable
data class FrameType(
    val name: FrameName,
    val definition: String,
    val slots: List<FrameSlot>,
    val gloss: String = definition
) {
    fun slot(name: String): FrameSlot? = slots.firstOrNull { it.name == name }
}

@Serializable
data class FrameInstance(
    val name: FrameInstanceName,
    val frame: FrameName,
    val arguments: Map<String, Set<IndividualName>>,
    val context: ContextName = SnepsDefaults.DefaultContext
)
