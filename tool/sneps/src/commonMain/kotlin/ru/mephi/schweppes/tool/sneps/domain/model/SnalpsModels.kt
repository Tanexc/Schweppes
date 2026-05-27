package ru.mephi.schweppes.tool.sneps.domain.model

import kotlinx.serialization.Serializable

@Serializable
data class GatnGrammar(
    val startState: String,
    val states: Map<String, GatnState>
)

@Serializable
data class GatnState(
    val name: String,
    val arcs: List<GatnArc>
)

@Serializable
data class GatnArc(
    val label: String,
    val target: String,
    val test: String? = null,
    val action: String? = null,
    val preAction: String? = null,
    val terminal: Boolean = false
)

@Serializable
data class GatnParseNode(
    val symbol: String,
    val token: String? = null,
    val children: List<GatnParseNode> = emptyList(),
    val semantics: Atom? = null
)

@Serializable
data class GatnParseResult(
    val success: Boolean,
    val tree: GatnParseNode?,
    val remainingTokens: List<String>,
    val trace: List<String>
)

@Serializable
data class LexicalEntry(
    val surface: String,
    val lemma: String = surface,
    val category: String,
    val features: Map<String, String> = emptyMap()
)

@Serializable
data class MorphologicalAnalysis(
    val token: String,
    val entries: List<LexicalEntry>
)
