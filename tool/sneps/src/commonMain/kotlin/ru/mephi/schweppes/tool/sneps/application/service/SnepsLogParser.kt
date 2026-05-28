package ru.mephi.schweppes.tool.sneps.application.service

import ru.mephi.schweppes.tool.sneps.domain.model.*

class SnepsLogParser(private val source: String) {
    private val lexer = SnepsLogLexer(source)

    fun parseCommands(): List<SnepsLogCommand> {
        val commands = mutableListOf<SnepsLogCommand>()
        while (!lexer.peek().isEnd) {
            lexer.skipTerminators()
            if (lexer.peek().isEnd) break
            commands += parseCommand()
            lexer.consumeTerminalIfPresent()
        }
        return commands
    }

    private fun parseCommand(): SnepsLogCommand {
        val token = lexer.peek()
        if (token.text == "%") {
            lexer.next()
            return SnepsLogCommand.RawSnepsUl(lexer.readUntilTerminal())
        }
        if (token.text == "^") {
            lexer.next()
            return SnepsLogCommand.RawSnepsUl("^ ${lexer.readUntilTerminal()}")
        }
        val lower = token.text.lowercase()
        return when (lower) {
            "ask" -> {
                lexer.next()
                SnepsLogCommand.Ask(parseWff())
            }
            "askifnot" -> {
                lexer.next()
                SnepsLogCommand.AskIfNot(parseWff())
            }
            "askwh" -> {
                lexer.next()
                SnepsLogCommand.AskWh(parseWff())
            }
            "askwhnot" -> {
                lexer.next()
                SnepsLogCommand.AskWhNot(parseWff())
            }
            "activate" -> {
                lexer.next()
                SnepsLogCommand.Activate(parseWff())
            }
            "activate!" -> {
                lexer.next()
                SnepsLogCommand.ActivateBang(parseWff())
            }
            "clear-infer" -> {
                lexer.next(); SnepsLogCommand.ClearInfer
            }
            "clearkb" -> {
                lexer.next(); SnepsLogCommand.ClearKb
            }
            "define-frame" -> parseDefineFrame()
            "define-path" -> parseDefinePath()
            "describe-terms" -> {
                lexer.next()
                val patterns = mutableListOf<String>()
                while (!lexer.peek().isTerminal) {
                    patterns += lexer.next().text
                }
                SnepsLogCommand.DescribeTerms(patterns)
            }
            "list-terms" -> {
                lexer.next(); SnepsLogCommand.ListTerms
            }
            "list-wffs" -> {
                lexer.next(); SnepsLogCommand.ListWffs
            }
            "set-context" -> {
                lexer.next()
                SnepsLogCommand.SetContext(lexer.next().text)
            }
            "add-to-context" -> {
                lexer.next()
                val context = lexer.next().text
                SnepsLogCommand.AddToContext(context, parseWff())
            }
            "remove-from-context" -> {
                lexer.next()
                val context = lexer.next().text
                SnepsLogCommand.RemoveFromContext(context, parseWff())
            }
            "set-default-context" -> {
                lexer.next()
                SnepsLogCommand.SetDefaultContext(lexer.next().text)
            }
            "set-mode-1" -> {
                lexer.next(); SnepsLogCommand.SetMode1
            }
            "set-mode-2" -> {
                lexer.next(); SnepsLogCommand.SetMode2
            }
            "set-mode-3" -> {
                lexer.next(); SnepsLogCommand.SetMode3
            }
            "set-mode" -> {
                lexer.next()
                val mode = when (lexer.next().text.lowercase()) {
                    "1" -> SnepsLogMode.Mode1
                    "2" -> SnepsLogMode.Mode2
                    "3" -> SnepsLogMode.Mode3
                    else -> SnepsLogMode.Mode1
                }
                val preserve = lexer.consumeOptionalSymbol("t")
                SnepsLogCommand.SetMode(mode, preserve)
            }
            "show" -> {
                lexer.next(); SnepsLogCommand.Show()
            }
            "perform" -> {
                lexer.next(); SnepsLogCommand.Perform(parseWff())
            }
            "normal" -> {
                lexer.next(); SnepsLogCommand.Normal
            }
            "expert" -> {
                lexer.next(); SnepsLogCommand.Expert
            }
            "unlabeled" -> {
                lexer.next(); SnepsLogCommand.Unlabeled
            }
            "load" -> {
                lexer.next(); SnepsLogCommand.Load(lexer.next().text)
            }
            else -> {
                val wff = parseWff()
                val terminal = if (lexer.peek().kind == SnepsLogTokenKind.Terminal) lexer.next().text else null
                when (terminal) {
                    "!" -> SnepsLogCommand.AssertWff(wff, activate = true)
                    "??" -> SnepsLogCommand.Ask(wff, positiveLimit = 0, negativeLimit = 0)
                    "?" -> SnepsLogCommand.Ask(wff)
                    else -> SnepsLogCommand.AssertWff(wff)
                }
            }
        }
    }

    private fun parseDefineFrame(): SnepsLogCommand.DefineFrame {
        lexer.expect("define-frame")
        val name = lexer.next().text
        val relations = parseSymbolList()
        val gloss = if (lexer.peek().kind == SnepsLogTokenKind.StringValue) lexer.next().text else null
        return SnepsLogCommand.DefineFrame(name, relations, gloss)
    }

    private fun parseDefinePath(): SnepsLogCommand.DefinePath {
        lexer.expect("define-path")
        val relation = lexer.next().text
        val rest = lexer.readUntilTerminal().trim()
        val path = if (rest.isBlank()) SnepsPath.Unit(UnitPath.Forward(RelationName(relation)))
        else SExpressionPathParser(rest).parse()
        return SnepsLogCommand.DefinePath(relation, path)
    }

    private fun parseWff(): SnepsLogWff {
        val first = parsePrefixedTerm()
        val op = lexer.peek().text.lowercase()
        if (op in setOf("and", "or", "<=>")) {
            val terms = mutableListOf(first)
            var operator = op
            while (lexer.peek().text.lowercase() in setOf("and", "or", "<=>")) {
                operator = lexer.next().text.lowercase()
                terms += parsePrefixedTerm()
            }
            return SnepsLogWff.Infix(
                when (operator) {
                    "and" -> SnepsLogInfixOperator.And
                    "or" -> SnepsLogInfixOperator.Or
                    else -> SnepsLogInfixOperator.Equivalent
                },
                terms
            )
        }
        val entail = lexer.peek().text
        if (entail in setOf("=>", "v=>", "&=>", "i=>")) {
            lexer.next()
            val consequent = parsePrefixedTerm()
            return SnepsLogWff.Entailment(
                when (entail) {
                    "v=>" -> SnepsLogEntailmentKind.OrEntailment
                    "&=>" -> SnepsLogEntailmentKind.AndEntailment
                    "i=>" -> SnepsLogEntailmentKind.NumericalEntailment
                    else -> SnepsLogEntailmentKind.AndEntailment
                },
                listOf(first),
                listOf(consequent)
            )
        }
        return first
    }

    private fun parsePrefixedTerm(): SnepsLogWff {
        val token = lexer.peek()
        return when (token.text.lowercase()) {
            "~" -> {
                lexer.next(); SnepsLogWff.Negated(parsePrefixedTerm())
            }
            "andor" -> parseAndOr()
            "thresh" -> parseThreshold()
            "all" -> parseAllTerm()
            "nexists" -> parseNExists()
            "{" -> SnepsLogWff.Atomic("set", parseTermSet())
            else -> parseAtomicTerm()
        }
    }

    private fun parseAtomicTerm(): SnepsLogWff {
        val head = lexer.next()
        if (head.text.startsWith("?")) return SnepsLogWff.Variable(head.text.drop(1))
        if (lexer.peek().text != "(") return SnepsLogWff.Atomic(head.text)
        lexer.expect("(")
        val args = mutableListOf<SnepsLogWff>()
        if (lexer.peek().text != ")") {
            do {
                args += parseWff()
            } while (lexer.consumeOptionalSymbol(","))
        }
        lexer.expect(")")
        return SnepsLogWff.Atomic(head.text, args)
    }

    private fun parseAndOr(): SnepsLogWff.AndOr {
        lexer.expect("andor")
        lexer.expect("(")
        val min = lexer.next().text.toInt()
        lexer.expect(",")
        val max = lexer.next().text.toInt()
        lexer.expect(")")
        return SnepsLogWff.AndOr(min, max, parseTermSet())
    }

    private fun parseThreshold(): SnepsLogWff.Threshold {
        lexer.expect("thresh")
        lexer.expect("(")
        val min = lexer.next().text.toInt()
        val max = if (lexer.consumeOptionalSymbol(",")) lexer.next().text.toInt() else null
        lexer.expect(")")
        return SnepsLogWff.Threshold(min, max, parseTermSet())
    }

    private fun parseAllTerm(): SnepsLogWff.Universal {
        lexer.expect("all")
        lexer.expect("(")
        val variables = parseSymbolSequenceUntil(")")
        lexer.expect("(")
        val body = parseWff()
        lexer.expect(")")
        return SnepsLogWff.Universal(variables, body)
    }

    private fun parseNExists(): SnepsLogWff.NumericalExists {
        lexer.expect("nexists")
        lexer.expect("(")
        val min = lexer.next().text.toIntOrNull()
        lexer.expect(",")
        val max = lexer.next().text.toIntOrNull()
        lexer.expect(",")
        val total = lexer.next().text.toIntOrNull()
        lexer.expect(")")
        lexer.expect("(")
        val variables = parseSymbolSequenceUntil(")")
        lexer.expect("(")
        val restrictions = parseTermSet()
        lexer.expect(":")
        val body = parseTermSet()
        lexer.expect(")")
        return SnepsLogWff.NumericalExists(min, max, total, variables, restrictions, body)
    }

    private fun parseTermSet(): List<SnepsLogWff> {
        if (lexer.consumeOptionalSymbol("{")) {
            val terms = mutableListOf<SnepsLogWff>()
            if (lexer.peek().text != "}") {
                do { terms += parseWff() } while (lexer.consumeOptionalSymbol(","))
            }
            lexer.expect("}")
            return terms
        }
        return listOf(parsePrefixedTerm())
    }

    private fun parseSymbolList(): List<String> {
        lexer.expect("(")
        val values = parseSymbolSequenceUntil(")")
        return values
    }

    private fun parseSymbolSequenceUntil(end: String): List<String> {
        val values = mutableListOf<String>()
        while (lexer.peek().text != end) {
            values += lexer.next().text
            lexer.consumeOptionalSymbol(",")
        }
        lexer.expect(end)
        return values
    }
}

private class SExpressionPathParser(private val source: String) {
    fun parse(): SnepsPath {
        val expressions = SExpressionParser(source).parseAll()
        return parsePath(expressions.firstOrNull() ?: SExpression.Symbol(source))
    }

    private fun parsePath(expression: SExpression): SnepsPath = when (expression) {
        is SExpression.Symbol -> if (expression.value.endsWith("-")) SnepsPath.Unit(UnitPath.Converse(RelationName(expression.value.dropLast(1)))) else SnepsPath.Unit(UnitPath.Forward(RelationName(expression.value)))
        is SExpression.Text -> SnepsPath.Unit(UnitPath.Forward(RelationName(expression.value)))
        is SExpression.Quoted -> parsePath(expression.value)
        is SExpression.ListValue -> {
            val head = (expression.values.firstOrNull() as? SExpression.Symbol)?.value?.lowercase()
            val tail = expression.values.drop(1)
            when (head) {
                "compose" -> SnepsPath.Compose(tail.filterNot { (it as? SExpression.Symbol)?.value == "!" }.map(::parsePath))
                "converse" -> reverse(parsePath(tail.first()))
                "kstar" -> SnepsPath.KStar(parsePath(tail.first()))
                "kplus" -> SnepsPath.KPlus(parsePath(tail.first()))
                "or" -> SnepsPath.Or(tail.map(::parsePath))
                "and" -> SnepsPath.And(tail.map(::parsePath))
                "not" -> SnepsPath.Not(parsePath(tail.first()))
                "relative-complement" -> SnepsPath.RelativeComplement(parsePath(tail[0]), parsePath(tail[1]))
                "irreflexive-restrict" -> SnepsPath.IrreflexiveRestrict(parsePath(tail.first()))
                else -> SnepsPath.Compose(expression.values.map(::parsePath))
            }
        }
    }

    private fun reverse(path: SnepsPath): SnepsPath = when (path) {
        is SnepsPath.Unit -> SnepsPath.Unit(
            when (val unit = path.unitPath) {
                is UnitPath.Forward -> UnitPath.Converse(unit.relation)
                is UnitPath.Converse -> UnitPath.Forward(unit.relation)
            }
        )
        is SnepsPath.Compose -> SnepsPath.Compose(path.paths.reversed().map(::reverse))
        else -> SnepsPath.Not(SnepsPath.Not(path))
    }
}

private enum class SnepsLogTokenKind { Symbol, StringValue, Terminal, End }

private data class SnepsLogToken(val text: String, val kind: SnepsLogTokenKind) {
    val isEnd: Boolean get() = kind == SnepsLogTokenKind.End
}

private class SnepsLogLexer(private val source: String) {
    private var index = 0
    var lastConsumedTerminal: String? = null
        private set

    fun peek(): SnepsLogToken {
        val old = index
        val token = next()
        index = old
        return token
    }

    fun next(): SnepsLogToken {
        skipWhitespaceAndComments()
        if (index >= source.length) return SnepsLogToken("", SnepsLogTokenKind.End)
        val c = source[index]
        if (c == '"') return readString()
        if (source.startsWith("??", index)) {
            index += 2
            return SnepsLogToken("??", SnepsLogTokenKind.Terminal)
        }
        if (c == '?' && index + 1 < source.length && (source[index + 1].isLetterOrDigit() || source[index + 1] == '_' || source[index + 1] == '-')) {
            val start = index
            index++
            while (index < source.length) {
                val ch = source[index]
                if (ch.isWhitespace() || ch in charArrayOf('(', ')', '{', '}', ',', ':', '.', '?', '!', '%', '^')) break
                index++
            }
            return SnepsLogToken(source.substring(start, index), SnepsLogTokenKind.Symbol)
        }
        if (c in charArrayOf('(', ')', '{', '}', ',', ':', '.', '?', '!', '%', '^')) {
            index++
            return SnepsLogToken(c.toString(), if (c in charArrayOf('.', '?', '!')) SnepsLogTokenKind.Terminal else SnepsLogTokenKind.Symbol)
        }
        val start = index
        while (index < source.length) {
            val ch = source[index]
            if (ch.isWhitespace() || ch in charArrayOf('(', ')', '{', '}', ',', ':', '.', '?', '!', '%', '^')) break
            index++
        }
        return SnepsLogToken(source.substring(start, index), SnepsLogTokenKind.Symbol)
    }

    fun expect(value: String) {
        val token = next()
        require(token.text == value) { "Expected '$value', got '${token.text}'" }
    }

    fun consumeOptionalSymbol(value: String): Boolean {
        if (peek().text != value) return false
        next()
        return true
    }

    fun skipTerminators() {
        while (peek().kind == SnepsLogTokenKind.Terminal) next()
    }

    fun consumeTerminalIfPresent() {
        if (peek().kind == SnepsLogTokenKind.Terminal) lastConsumedTerminal = next().text else lastConsumedTerminal = null
    }

    fun readUntilTerminal(): String {
        val start = index
        while (index < source.length && source[index] !in charArrayOf('.', '?', '!')) index++
        return source.substring(start, index).trim()
    }

    private fun readString(): SnepsLogToken {
        index++
        val builder = StringBuilder()
        while (index < source.length && source[index] != '"') {
            val ch = source[index++]
            if (ch == '\\' && index < source.length) builder.append(source[index++]) else builder.append(ch)
        }
        if (index < source.length && source[index] == '"') index++
        return SnepsLogToken(builder.toString(), SnepsLogTokenKind.StringValue)
    }

    private fun skipWhitespaceAndComments() {
        while (true) {
            while (index < source.length && source[index].isWhitespace()) index++
            if (index < source.length && source[index] == ';') {
                while (index < source.length && source[index] != '\n') index++
                continue
            }
            break
        }
    }
}
