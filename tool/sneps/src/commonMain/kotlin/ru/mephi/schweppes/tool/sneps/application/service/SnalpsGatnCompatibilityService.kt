package ru.mephi.schweppes.tool.sneps.application.service

import ru.mephi.schweppes.tool.sneps.domain.model.*

class SnalpsGatnCompatibilityService(
    private val grammar: GatnGrammar,
    private val lexicon: List<LexicalEntry>,
    private val semanticAction: (String, List<GatnParseNode>) -> Atom? = { _, _ -> null }
) {
    private val lexiconBySurface = lexicon.groupBy { it.surface.lowercase() }

    fun analyze(token: String): MorphologicalAnalysis = MorphologicalAnalysis(token, lexiconBySurface[token.lowercase()].orEmpty())

    fun parse(sentence: String): GatnParseResult = parse(sentence.split(Regex("\\s+")).filter { it.isNotBlank() })

    fun parse(tokens: List<String>): GatnParseResult {
        val trace = mutableListOf<String>()
        val result = parseState(grammar.startState, tokens, trace)
        return result ?: GatnParseResult(false, null, tokens, trace + "No parse")
    }

    private fun parseState(stateName: String, tokens: List<String>, trace: MutableList<String>): GatnParseResult? {
        val state = grammar.states[stateName] ?: return null
        trace += "state=$stateName tokens=${tokens.joinToString(" ")}"
        for (arc in state.arcs) {
            if (arc.terminal) {
                val node = GatnParseNode(stateName, semantics = semanticAction(stateName, emptyList()))
                return GatnParseResult(true, node, tokens, trace + "terminal $stateName")
            }
            val current = tokens.firstOrNull() ?: continue
            val lexicalMatch = lexiconBySurface[current.lowercase()].orEmpty().any { it.category == arc.label || it.lemma == arc.label }
            val labelMatch = lexicalMatch || current.equals(arc.label, ignoreCase = true)
            if (!labelMatch) continue
            val child = GatnParseNode(arc.label, current)
            val next = parseState(arc.target, tokens.drop(1), trace) ?: continue
            val node = GatnParseNode(stateName, children = listOf(child, next.tree).filterNotNull(), semantics = semanticAction(stateName, listOf(child) + listOfNotNull(next.tree)))
            return next.copy(tree = node)
        }
        return null
    }

    fun surface(node: GatnParseNode): String = buildString {
        fun visit(current: GatnParseNode) {
            current.token?.let { append(it).append(' ') }
            current.children.forEach(::visit)
        }
        visit(node)
    }.trim()
}
