package ru.mephi.schweppes.tool.sneps.application.service

import ru.mephi.schweppes.tool.sneps.domain.model.*

class SnalpsGatnCompatibilityService(
    private val grammar: GatnGrammar,
    private val lexicon: List<LexicalEntry>,
    private val semanticAction: (String, List<ParseTreeNode>) -> Atom? = { _, _ -> null }
) {
    private val lexiconBySurface = lexicon.groupBy { it.surface.lowercase() }
    private val parser = GatnParser(grammar, lexicon, semanticAction)

    fun analyze(token: String): MorphologicalAnalysis = MorphologicalAnalysis(token, lexiconBySurface[token.lowercase()].orEmpty())

    fun parse(sentence: String): ParseResult = parser.parse(sentence)

    fun parse(tokens: List<String>): ParseResult = parser.parse(tokens)

    fun surface(node: ParseTreeNode): String = parser.generateSurface(node)

    fun parseWithSemanticActions(sentence: String, engine: SnepsEngine): ParseResult {
        val semanticHandler = GatnParser.createSimpleSemanticActionHandler(engine)
        val enhancedParser = GatnParser(grammar, lexicon, semanticHandler)
        return enhancedParser.parse(sentence)
    }

    fun executeNaturalLanguageCommand(sentence: String, engine: SnepsEngine): CommandResult {
        val result = parseWithSemanticActions(sentence, engine)
        return if (result.success && result.semanticResult != null) {
            engine.assertFact(result.semanticResult)
            CommandResult(
                success = true,
                output = listOf("Parsed: ${surface(result.tree?.root ?: ParseTreeNode("empty"))}", "Asserted: ${result.semanticResult.render()}"),
                semanticResult = result.semanticResult
            )
        } else {
            CommandResult(
                success = false,
                output = listOf("Parse failed: ${result.trace.lastOrNull() ?: "unknown error"}"),
                errors = result.trace
            )
        }
    }
}

@Serializable
data class CommandResult(
    val success: Boolean,
    val output: List<String>,
    val errors: List<String> = emptyList(),
    val semanticResult: Atom? = null
)
