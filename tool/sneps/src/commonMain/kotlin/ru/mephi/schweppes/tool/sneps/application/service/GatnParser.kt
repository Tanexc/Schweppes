package ru.mephi.schweppes.tool.sneps.application.service

import ru.mephi.schweppes.tool.sneps.domain.model.*

class GatnParser(
    private val grammar: GatnGrammar,
    private val lexicon: List<LexicalEntry> = emptyList(),
    private val semanticActionHandler: (String, List<ParseTreeNode>) -> Atom? = { _, _ -> null }
) {
    fun parse(input: String): ParseResult = parse(input.split(Regex("\\s+")).filter { it.isNotBlank() })

    fun parse(tokens: List<String>): ParseResult {
        val trace = mutableListOf<String>()
        val result = parseState(grammar.startState, tokens, trace, mutableMapOf())
        return result ?: ParseResult(false, null, tokens, trace + "no parse", null)
    }

    fun analyze(token: String): MorphologicalAnalysis = MorphologicalAnalysis(
        token,
        lexicon.filter { it.surface.equals(token, ignoreCase = true) || it.lemma.equals(token, ignoreCase = true) }
            .ifEmpty { listOf(LexicalEntry(token, token.lowercase(), "unknown")) }
    )

    private fun parseState(stateName: String, tokens: List<String>, trace: MutableList<String>, variables: MutableMap<String, ParseTreeNode>): ParseResult? {
        val state = grammar.states[stateName] ?: return null
        trace += "enter $stateName with ${tokens.joinToString(" ")}"
        
        if (state.arcs.isEmpty()) {
            val node = ParseTreeNode(stateName)
            val semanticResult = semanticActionHandler(stateName, listOf(node))
            return ParseResult(true, ParseTree(node, semanticResult), tokens, trace, semanticResult)
        }
        
        for (arc in state.arcs) {
            val token = tokens.firstOrNull()
            val accepted = when {
                arc.terminal && token != null -> arc.label.equals(token, ignoreCase = true) || analyze(token).entries.any { it.category == arc.label || it.lemma == arc.label }
                !arc.terminal -> true
                else -> false
            }
            if (!accepted) continue
            
            val nextTokens = if (arc.terminal) tokens.drop(1) else tokens
            val child = ParseTreeNode(arc.label, if (arc.terminal) token else null)
            
            val sub = parseState(arc.target, nextTokens, trace, variables)
            if (sub != null && sub.success) {
                val children = listOf(child) + listOfNotNull(sub.tree?.root)
                val node = ParseTreeNode(stateName, children = children)
                val semanticResult = semanticActionHandler(stateName, children)
                
                return ParseResult(true, ParseTree(node, semanticResult), sub.remainingTokens, trace, semanticResult)
            }
        }
        return null
    }

    fun generateSurface(node: ParseTreeNode): String = buildString {
        fun visit(current: ParseTreeNode) {
            current.token?.let { append(it).append(' ') }
            current.children.forEach(::visit)
        }
        visit(node)
    }.trim()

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

        fun createSimpleSemanticActionHandler(engine: SnepsEngine): (String, List<ParseTreeNode>) -> Atom? = { stateName, children ->
            when (stateName) {
                "S" -> {
                    val subject = children.firstOrNull { it.symbol == "NP" }?.children?.firstOrNull()?.token
                    val verb = children.firstOrNull { it.symbol == "VP" }?.children?.firstOrNull()?.token
                    val obj = children.firstOrNull { it.symbol == "VP" }?.children?.firstOrNull { it.symbol == "OBJ" }?.children?.firstOrNull()?.token
                    
                    if (subject != null && verb != null && obj != null) {
                        Atom(verb, listOf(Term.Constant(subject), Term.Constant(obj)))
                    } else null
                }
                else -> null
            }
        }
    }
}
