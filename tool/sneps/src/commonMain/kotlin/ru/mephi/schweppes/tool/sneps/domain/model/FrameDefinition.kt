package ru.mephi.schweppes.tool.sneps.domain.model

import kotlinx.serialization.Serializable

/**
 * Spec-aligned frame definition built around plain strings and ISA chains.
 * Existing [FrameType] uses [ConceptName] slot domains for the LMS demo. This lighter-weight
 * definition is what the SNePSUL / SNePSLOG surface speaks (`define-frame foo (a b c)`).
 */
@Serializable
data class FrameDefinition(
    val name: String,
    val slots: List<FrameSlotDefinition>,
    val parents: List<String> = emptyList(),
    val gloss: String = ""
) {
    fun slot(slotName: String): FrameSlotDefinition? = slots.firstOrNull { it.name == slotName }
}

@Serializable
data class FrameSlotDefinition(
    val name: String,
    val required: Boolean = false,
    val valueType: String? = null
)

/**
 * A simple instance binding that maps slot names to a single [NodeId] value, suitable for the
 * spec-shaped knowledge base where each slot carries one filler. Multi-value bindings are
 * represented through the legacy [FrameInstance.arguments] map.
 */
@Serializable
data class FrameDefinitionInstance(
    val frameType: String,
    val slotValues: Map<String, NodeId>
)

/**
 * Trivial ISA support — a frame inherits another frame's slots.
 * Tracked separately from concept ISA so adapters can show frame hierarchies independently.
 */
@Serializable
data class FrameIsa(val child: String, val parent: String)
