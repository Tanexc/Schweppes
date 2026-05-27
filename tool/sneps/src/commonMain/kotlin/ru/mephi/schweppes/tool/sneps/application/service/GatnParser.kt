package ru.mephi.schweppes.tool.sneps.application.service

import ru.mephi.schweppes.tool.sneps.domain.model.*

class GatnParser(
    private val grammar: GatnGrammar,
    private val lexicon: List<LexicalEntry> = emptyList()
) {
    fun parse(input: String): GatnParseResult = parse(input.split(Regex("\\s+")).filter { it.isNotBlank() })

    fun parse(tokens: List<String>): GatnParseResult {
        val trace = mutableListOf<String>()
        val result = parseState(grammar.startState, tokens, trace)
        return result ?: GatnParseResult(false, null, tokens, trace + "no parse")
    }

    fun analyze(token: String): MorphologicalAnalysis = MorphologicalAnalysis(
        token,
        lexicon.filter { it.surface.equals(token, ignoreCase = true) || it.lemma.equals(token, ignoreCase = true) }
            .ifEmpty { listOf(LexicalEntry(token, token.lowercase(), "unknown")) }
    )

    private fun parseState(stateName: String, tokens: List<String>, trace: MutableList<String>): GatnParseResult? {
        val state = grammar.states[stateName] ?: return null
        trace += "enter $stateName with ${tokens.joinToString(" ")}"
        if (state.arcs.isEmpty()) return GatnParseResult(true, GatnParseNode(stateName), tokens, trace)
        for (arc in state.arcs) {
            val token = tokens.firstOrNull()
            val accepted = when {
                arc.terminal && token != null -> arc.label.equals(token, ignoreCase = true) || analyze(token).entries.any { it.category == arc.label || it.lemma == arc.label }
                !arc.terminal -> true
                else -> false
            }
            if (!accepted) continue
            val nextTokens = if (arc.terminal) tokens.drop(1) else tokens
            val child = GatnParseNode(arc.label, if (arc.terminal) token else null)
            val sub = parseState(arc.target, nextTokens, trace)
            if (sub != null && sub.success) {
                return GatnParseResult(true, GatnParseNode(stateName, children = listOf(child) + listOfNotNull(sub.tree)), sub.remainingTokens, trace)
            }
        }
        return null
    }

    companion object {
        fun defaultMiniGrammar(): GatnGrammar = GatnGrammar(
            startState = "S",
            states = mapOf(
                "S" to GatnState("S", listOf(GatnArc("NP", "VP"))),
                "VP" to GatnState("VP", listOf(GatnArc("verb", "OBJ", terminal = true))),
                "OBJ" to GatnState("OBJ", listOf(GatnArc("noun", "END", terminal = true))),
                "END" to GatnState("END", emptyList())
            )
        )
    }
}
