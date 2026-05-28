package ru.mephi.schweppes.tool.sneps.domain.model

import kotlinx.serialization.Serializable

@Serializable
data class GatnGrammar(
    val startState: String,
    val states: Map<String, GatnState>,
    val lexicon: List<LexicalEntry> = emptyList()
)

@Serializable
data class Grammar(
    val name: String,
    val startState: String,
    val states: Map<String, State>,
    val lexicon: List<LexicalEntry> = emptyList()
)

@Serializable
data class State(
    val name: String,
    val arcs: List<Arc>
)

@Serializable
data class Arc(
    val label: String,
    val target: String,
    val type: ArcType = ArcType.Terminal,
    val test: Test? = null,
    val action: Action? = null,
    val preAction: PreAction? = null
)

@Serializable
enum class ArcType {
    Terminal,
    NonTerminal,
    Jump
}

@Serializable
data class SemanticAction(
    val name: String,
    val parameters: List<String> = emptyList(),
    val resultVariable: String? = null
)

@Serializable
data class ParseResult(
    val success: Boolean,
    val tree: ParseTree?,
    val remainingTokens: List<String>,
    val trace: List<String>,
    val semanticResult: Atom? = null
)

@Serializable
data class Test(
    val condition: String,
    val parameters: List<String> = emptyList()
)

@Serializable
data class Action(
    val type: String,
    val parameters: List<String> = emptyList()
)

@Serializable
data class PreAction(
    val type: String,
    val parameters: List<String> = emptyList()
)

@Serializable
data class TerminalAction(
    val symbol: String,
    val semanticAction: String? = null
)

@Serializable
data class ParseTree(
    val root: ParseTreeNode,
    val semanticResult: Atom? = null
)

@Serializable
data class ParseTreeNode(
    val symbol: String,
    val token: String? = null,
    val children: List<ParseTreeNode> = emptyList(),
    val semanticValue: Atom? = null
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
