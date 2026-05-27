package ru.mephi.schweppes.tool.sneps.domain.model

import kotlinx.serialization.Serializable

@Serializable
enum class NodeKind {
    Base,
    Variable,
    Molecular,
    Pattern,
    Act
}

@Serializable
data class SemanticNode(
    val id: NodeId,
    val kind: NodeKind,
    val displayName: String = id.value,
    val outgoing: Map<RelationName, Set<NodeId>> = emptyMap(),
    val assertedIn: Set<ContextName> = emptySet(),
    val support: Set<NodeId> = emptySet()
) {
    val asserted: Boolean get() = assertedIn.isNotEmpty()

    fun structuralKey(): String = outgoing.entries
        .sortedBy { it.key.value }
        .joinToString("|") { (relation, targets) ->
            relation.value + ":" + targets.map { it.value }.sorted().joinToString(",")
        }
}

@Serializable
data class NetworkContext(
    val name: ContextName,
    val hypotheses: Set<NodeId> = emptySet(),
    val restrictions: Set<Set<NodeId>> = emptySet(),
    val aliases: Set<String> = setOf(name.value)
)

@Serializable
data class RelationDefinition(
    val name: RelationName,
    val description: String = "",
    val system: Boolean = false
)
