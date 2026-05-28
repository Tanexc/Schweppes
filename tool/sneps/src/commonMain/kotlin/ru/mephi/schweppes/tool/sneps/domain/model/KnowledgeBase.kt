package ru.mephi.schweppes.tool.sneps.domain.model

import kotlinx.serialization.Serializable

/**
 * Spec-shaped representation of a SNePS context.
 *
 * The legacy [NetworkContext] is intentionally preserved unchanged because the engine and
 * existing tests rely on it. This data class exposes the richer view required by the workbench:
 * aliases, asserted nodes (the hypothesis closure), restriction sets and a derived support map.
 */
@Serializable
data class Context(
    val id: String,
    val name: String,
    val aliases: List<String> = emptyList(),
    val hypothesisSet: Set<NodeId> = emptySet(),
    val assertedNodes: Set<NodeId> = emptySet(),
    val restrictionSets: List<RestrictionSet> = emptyList(),
    val derivedSupports: Map<NodeId, SupportSet> = emptyMap()
) {
    companion object {
        fun fromLegacy(legacy: NetworkContext, derivedSupports: Map<NodeId, SupportSet> = emptyMap()): Context {
            val baseId = legacy.name.value
            return Context(
                id = baseId,
                name = baseId,
                aliases = legacy.aliases.toList(),
                hypothesisSet = legacy.hypotheses,
                assertedNodes = legacy.hypotheses,
                restrictionSets = legacy.restrictions.mapIndexed { index, set ->
                    RestrictionSet("$baseId-restrict-$index", set, "")
                },
                derivedSupports = derivedSupports
            )
        }
    }
}

/**
 * The aggregate model used by the workbench. The engine holds the canonical, mutable state;
 * this read/write structure provides a side-table view of the additional indices required by
 * the spec but not yet maintained by the engine itself.
 *
 * All fields are intentionally mutable so adapters can populate them incrementally while the
 * engine produces new nodes. Consumers should treat snapshots as read-only.
 */
class KnowledgeBase {
    val nodeRegistry: MutableMap<NodeId, SnepsNode> = linkedMapOf()
    val relationRegistry: MutableMap<String, Relation> = linkedMapOf()
    val contextRegistry: MutableMap<String, Context> = linkedMapOf()
    val pathDefinitions: MutableMap<String, PathExpression> = linkedMapOf()
    val supportIndex: MutableMap<NodeId, Set<SupportSet>> = linkedMapOf()
    val incomingArcIndex: MutableMap<NodeId, Set<Arc>> = linkedMapOf()
    val outgoingArcIndex: MutableMap<NodeId, Set<Arc>> = linkedMapOf()
    val commandHistory: MutableList<String> = mutableListOf()
    val inferenceJournal: MutableList<InferenceJournalEvent> = mutableListOf()
    val frameDefinitions: MutableMap<String, FrameDefinition> = linkedMapOf()

    fun clear() {
        nodeRegistry.clear()
        relationRegistry.clear()
        contextRegistry.clear()
        pathDefinitions.clear()
        supportIndex.clear()
        incomingArcIndex.clear()
        outgoingArcIndex.clear()
        commandHistory.clear()
        inferenceJournal.clear()
        frameDefinitions.clear()
    }

    fun indexArc(arc: Arc) {
        outgoingArcIndex.merge(arc.source, setOf(arc)) { old, new -> old + new }
        incomingArcIndex.merge(arc.target, setOf(arc)) { old, new -> old + new }
    }

    fun recordCommand(commandText: String) {
        commandHistory += commandText
    }

    fun recordJournal(event: InferenceJournalEvent) {
        inferenceJournal += event
    }
}

/**
 * Typed event emitted whenever the engine derives or revises a fact. Stored in
 * [KnowledgeBase.inferenceJournal] and surfaced to the UI as
 * [ru.mephi.schweppes.tool.sneps.dto.InferenceJournalEventDto].
 */
@Serializable
data class InferenceJournalEvent(
    val type: InferenceJournalEventType,
    val description: String,
    val nodeIds: List<NodeId> = emptyList(),
    val timestamp: Long = 0L,
    val payload: Map<String, String> = emptyMap()
)

@Serializable
enum class InferenceJournalEventType {
    COMMAND,
    ASSERT,
    BUILD,
    ERASE,
    DEDUCE,
    PERFORM,
    CONTEXT,
    CONTRADICTION,
    CULPRIT_SELECTED,
    ACTION,
    INFO,
    ERROR
}
