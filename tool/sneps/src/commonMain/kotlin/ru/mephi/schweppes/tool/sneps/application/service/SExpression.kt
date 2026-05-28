package ru.mephi.schweppes.tool.sneps.application.service

/**
 * Source location attached to every parsed S-expression so the runner can produce
 * diagnostic messages that point at concrete file positions.
 *
 * Both [line] and [column] are 1-based. Off-by-default values match "unknown" and are emitted
 * when an expression is reconstructed programmatically rather than parsed from text.
 */
internal data class SourcePosition(val line: Int = 0, val column: Int = 0) {
    companion object {
        val Unknown = SourcePosition()
    }
}

internal sealed interface SExpression {
    val position: SourcePosition

    data class Symbol(val value: String, override val position: SourcePosition = SourcePosition.Unknown) : SExpression
    data class Text(val value: String, override val position: SourcePosition = SourcePosition.Unknown) : SExpression
    data class ListValue(val values: List<SExpression>, override val position: SourcePosition = SourcePosition.Unknown) : SExpression
    /** A `'expression` form — preserves the quoted child so the runner can decide its meaning. */
    data class Quoted(val value: SExpression, override val position: SourcePosition = SourcePosition.Unknown) : SExpression
}

internal class SExpressionParseException(message: String, val line: Int, val column: Int) :
    RuntimeException("$message at line $line, column $column")

internal class SExpressionParser(private val source: String) {
    private var index = 0
    private var line = 1
    private var column = 1

    fun parseAll(): List<SExpression> {
        val result = mutableListOf<SExpression>()
        skipWhitespaceAndComments()
        while (!eof()) {
            result += parseOne()
            skipWhitespaceAndComments()
        }
        return result
    }

    private fun parseOne(): SExpression {
        skipWhitespaceAndComments()
        if (eof()) throw error("Unexpected end of input")
        val pos = currentPosition()
        return when (peek()) {
            '(' -> parseList(pos)
            '"' -> parseText(pos)
            '\'' -> parseQuoted(pos)
            else -> parseSymbol(pos)
        }
    }

    private fun parseList(pos: SourcePosition): SExpression.ListValue {
        expect('(')
        val values = mutableListOf<SExpression>()
        skipWhitespaceAndComments()
        while (!eof() && peek() != ')') {
            values += parseOne()
            skipWhitespaceAndComments()
        }
        if (eof()) throw error("Unterminated list")
        expect(')')
        return SExpression.ListValue(values, pos)
    }

    private fun parseText(pos: SourcePosition): SExpression.Text {
        expect('"')
        val builder = StringBuilder()
        while (!eof() && peek() != '"') {
            val char = advance()
            if (char == '\\' && !eof()) builder.append(advance()) else builder.append(char)
        }
        if (eof()) throw error("Unterminated string literal")
        expect('"')
        return SExpression.Text(builder.toString(), pos)
    }

    private fun parseQuoted(pos: SourcePosition): SExpression.Quoted {
        expect('\'')
        return SExpression.Quoted(parseOne(), pos)
    }

    private fun parseSymbol(pos: SourcePosition): SExpression.Symbol {
        val builder = StringBuilder()
        while (!eof()) {
            val char = peek()
            if (char.isWhitespace() || char == '(' || char == ')' || char == ';' || char == '"' || char == '\'') break
            builder.append(advance())
        }
        return SExpression.Symbol(builder.toString(), pos)
    }

    private fun skipWhitespaceAndComments() {
        var again: Boolean
        do {
            again = false
            while (!eof() && peek().isWhitespace()) advance()
            if (!eof() && peek() == ';') {
                while (!eof() && peek() != '\n') advance()
                again = true
            }
        } while (again)
    }

    private fun expect(char: Char) {
        if (eof() || source[index] != char) throw error("Expected '$char'")
        advance()
    }

    private fun advance(): Char {
        val ch = source[index++]
        if (ch == '\n') {
            line++; column = 1
        } else {
            column++
        }
        return ch
    }

    private fun peek(): Char = source[index]
    private fun eof(): Boolean = index >= source.length
    private fun currentPosition(): SourcePosition = SourcePosition(line, column)
    private fun error(message: String): SExpressionParseException = SExpressionParseException(message, line, column)
}
